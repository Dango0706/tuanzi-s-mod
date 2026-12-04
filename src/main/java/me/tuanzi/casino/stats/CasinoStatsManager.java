package me.tuanzi.casino.stats;

import me.tuanzi.network.CasinoStatsSyncS2CPacket;
import me.tuanzi.util.ModLog;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 赌场统计服务端管理入口：负责记录局数与盈亏、输出调试日志以及同步客户端。
 */
public final class CasinoStatsManager {
    private CasinoStatsManager() {
    }

    /**
     * 记录玩家在一台赌场机器上的单局结算统计，并在玩家在线时立即同步。
     */
    public static void recordRound(
            @Nullable ServerLevel level,
            @Nullable UUID playerUuid,
            String machineType,
            Collection<ItemStack> wagerStacks,
            Collection<ItemStack> payoutStacks,
            @Nullable CasinoRoundOutcome fallbackOutcome
    ) {
        if (level == null || playerUuid == null || !CasinoStatsData.MACHINE_TYPES.contains(machineType)) {
            return;
        }
        MinecraftServer server = level.getServer();
        Map<Identifier, Long> wagered = CasinoStatsData.aggregateStacks(wagerStacks);
        Map<Identifier, Long> payout = CasinoStatsData.aggregateStacks(payoutStacks);
        Optional<CasinoStatsData.RoundDelta> optDelta = CasinoStatsData.evaluateRound(wagered, payout, fallbackOutcome);
        if (optDelta.isEmpty()) {
            return;
        }

        CasinoStatsData.RoundDelta delta = optDelta.get();
        CasinoStatsSavedData data = CasinoStatsSavedData.get(server);
        data.recordRound(playerUuid, machineType, delta);

        ServerPlayer onlinePlayer = server.getPlayerList().getPlayer(playerUuid);
        StringBuilder detail = new StringBuilder();
        for (Map.Entry<Identifier, CasinoStatsData.ItemStat> entry : delta.itemDeltas().entrySet()) {
            if (!detail.isEmpty()) {
                detail.append(", ");
            }
            CasinoStatsData.ItemStat st = entry.getValue();
            detail.append(entry.getKey())
                    .append("(押=").append(st.bet())
                    .append(", 净赢=").append(st.won())
                    .append(", 净输=").append(st.lost()).append(")");
        }
        ModLog.debug(onlinePlayer, "【赌场统计】玩家UUID=%s, 机器=%s, 结果=%s, 明细=[%s]",
                playerUuid, machineType, delta.outcome(), detail);

        if (onlinePlayer != null) {
            syncToPlayer(onlinePlayer);
        }
    }

    /**
     * 将玩家当前的全部赌场统计同步至其客户端。
     */
    public static void syncToPlayer(@Nullable ServerPlayer player) {
        if (player == null) {
            return;
        }
        MinecraftServer server = player.level().getServer();
        CasinoStatsData.PlayerCasinoStats stats = CasinoStatsSavedData.get(server).getStats(player.getUUID());
        ServerPlayNetworking.send(player, new CasinoStatsSyncS2CPacket(stats));
    }

    /**
     * 获取指定玩家的赌场统计快照。
     */
    public static CasinoStatsData.PlayerCasinoStats getPlayerStats(MinecraftServer server, UUID playerUuid) {
        return CasinoStatsSavedData.get(server).getStats(playerUuid);
    }

    /**
     * 重置指定玩家全部或某台机器的赌场统计，并在在线时同步。
     */
    public static void reset(MinecraftServer server, UUID playerUuid, @Nullable String machineType) {
        CasinoStatsSavedData.get(server).reset(playerUuid, machineType);
        ServerPlayer onlinePlayer = server.getPlayerList().getPlayer(playerUuid);
        ModLog.debug(onlinePlayer, "【赌场统计】已重置玩家统计 UUID=%s, 机器范围=%s",
                playerUuid, (machineType == null || machineType.isEmpty()) ? "all" : machineType);
        if (onlinePlayer != null) {
            syncToPlayer(onlinePlayer);
        }
    }

    /**
     * 安全解析 UUID 字符串，非法或空字符串返回 null。
     */
    public static @Nullable UUID parseUuid(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
