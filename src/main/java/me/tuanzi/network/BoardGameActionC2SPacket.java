package me.tuanzi.network;

import me.tuanzi.Tuanzis_mod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * 棋盘对局设置、应战与认输/和棋操作 C2S 数据包。
 */
public record BoardGameActionC2SPacket(BlockPos pos, int action) implements CustomPacketPayload {
    public static final int ACTION_TOGGLE_SIDE = 0;
    public static final int ACTION_CONFIRM_WAITING = 1;
    public static final int ACTION_CANCEL_WAITING = 2;
    public static final int ACTION_AUTO_FILL_WAGER = 3;
    public static final int ACTION_ACCEPT_CHALLENGE = 4;
    public static final int ACTION_DECLINE_CHALLENGE = 5;
    public static final int ACTION_RESIGN = 6;
    public static final int ACTION_OFFER_OR_ACCEPT_DRAW = 7;
    public static final int ACTION_REJECT_DRAW = 8;

    public static final CustomPacketPayload.Type<BoardGameActionC2SPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "board_game_action"));

    public static final StreamCodec<FriendlyByteBuf, BoardGameActionC2SPacket> CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC,
                    BoardGameActionC2SPacket::pos,
                    ByteBufCodecs.VAR_INT,
                    BoardGameActionC2SPacket::action,
                    BoardGameActionC2SPacket::new
            );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
