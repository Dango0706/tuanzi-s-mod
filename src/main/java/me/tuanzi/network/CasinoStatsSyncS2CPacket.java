package me.tuanzi.network;

import me.tuanzi.Tuanzis_mod;
import me.tuanzi.casino.stats.CasinoStatsData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * 服务端同步玩家全部赌场统计数据至客户端（S2C）。
 */
public record CasinoStatsSyncS2CPacket(CasinoStatsData.PlayerCasinoStats stats) implements CustomPacketPayload {
    public static final Type<CasinoStatsSyncS2CPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "casino_stats_sync"));

    public static final StreamCodec<FriendlyByteBuf, CasinoStatsSyncS2CPacket> CODEC = StreamCodec.composite(
            CasinoStatsData.PlayerCasinoStats.STREAM_CODEC,
            CasinoStatsSyncS2CPacket::stats,
            CasinoStatsSyncS2CPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
