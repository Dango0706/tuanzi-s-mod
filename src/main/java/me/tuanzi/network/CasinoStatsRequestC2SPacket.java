package me.tuanzi.network;

import me.tuanzi.Tuanzis_mod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * 客户端请求同步自身赌场统计数据（C2S）。
 */
public record CasinoStatsRequestC2SPacket() implements CustomPacketPayload {
    public static final CasinoStatsRequestC2SPacket INSTANCE = new CasinoStatsRequestC2SPacket();

    public static final Type<CasinoStatsRequestC2SPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "casino_stats_request"));

    public static final StreamCodec<FriendlyByteBuf, CasinoStatsRequestC2SPacket> CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
