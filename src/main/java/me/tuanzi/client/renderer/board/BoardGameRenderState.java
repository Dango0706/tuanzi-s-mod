package me.tuanzi.client.renderer.board;

import me.tuanzi.game.board.BoardGamePhase;
import me.tuanzi.game.board.BoardGameResult;
import me.tuanzi.game.board.BoardGameType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

/**
 * 棋盘方块实体渲染状态基类。
 */
@Environment(EnvType.CLIENT)
public class BoardGameRenderState extends BlockEntityRenderState {
    public Direction facing = Direction.NORTH;
    public BoardGameType gameType = BoardGameType.GOMOKU;
    public BoardGamePhase phase = BoardGamePhase.IDLE;
    public BoardGameResult result = BoardGameResult.NONE;
    public boolean hostIsFirst = true;
    public String hostName = "";
    public String firstPlayerName = "";
    public String secondPlayerName = "";
    public boolean wagerEnabled = false;
    public Component wagerItemName = Component.empty();
    public int wagerCount = 0;
    public boolean firstAway = false;
    public int firstAwaySeconds = 0;
    public boolean secondAway = false;
    public int secondAwaySeconds = 0;
    public boolean hasDrawOffer = false;
    public int turnCount = 0;
    public boolean firstSideTurn = true;
    public double cameraDistSqr = 0.0;
}
