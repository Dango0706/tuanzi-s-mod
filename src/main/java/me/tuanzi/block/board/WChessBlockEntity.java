package me.tuanzi.block.board;

import me.tuanzi.game.board.BoardGameResult;
import me.tuanzi.game.board.BoardGameType;
import me.tuanzi.game.board.record.WChessNotation;
import me.tuanzi.game.board.wchess.WChessBoardHelper;
import me.tuanzi.game.board.wchess.WChessPosition;
import me.tuanzi.init.ModBlocks;
import me.tuanzi.init.ModSounds;
import me.tuanzi.util.ModLog;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * 国际象棋棋盘方块实体（白方先手，黑方后手）。
 */
public class WChessBlockEntity extends AbstractBoardGameBlockEntity {
    private static final String KEY_FEN = "WChessFen";
    private static final String KEY_SELECT_POINT = "WChessSelectPoint";

    private final WChessPosition chessData;
    private int selectChessPoint = 0;

    public WChessBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.WCHESS_BLOCK_ENTITY, pos, state);
        this.chessData = new WChessPosition();
        this.chessData.fromFen(WChessBoardHelper.INIT_FEN);
    }

    @Override
    public BoardGameType getGameType() {
        return BoardGameType.WCHESS;
    }

    @Override
    protected void resetBoardData() {
        this.chessData.fromFen(WChessBoardHelper.INIT_FEN);
        this.selectChessPoint = 0;
    }

    private Vec3 toRotatedClickPos(Vec3 localHitPos, BoardPart part, Direction facing) {
        return localHitPos
                .add(part.getPosX() - 0.5, 0, part.getPosY() - 0.5)
                .yRot(facing.toYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    public boolean isClickResetArea(Vec3 localHitPos, BoardPart part, Direction facing) {
        return WChessBoardHelper.isClickResetArea(toRotatedClickPos(localHitPos, part, facing));
    }

    @Override
    public boolean isFirstSideTurn() {
        return WChessBoardHelper.isWhiteTurn(this.chessData);
    }

    @Override
    protected boolean handleBoardClick(ServerPlayer player, boolean isFirstSide, Vec3 localHitPos, BoardPart part, Direction facing) {
        Vec3 clickPos = toRotatedClickPos(localHitPos, part, facing);
        int nowClick = WChessBoardHelper.getClickPosition(clickPos);
        if (nowClick < 0 || !WChessPosition.IN_BOARD(nowClick)) {
            return false;
        }

        byte[] squares = chessData.squares;
        int sdPlayer = chessData.sdPlayer;
        int preClick = this.selectChessPoint;
        if (preClick < 0 || preClick >= squares.length) {
            preClick = 0;
        }
        byte prePiece = squares[preClick];
        byte nowPiece = squares[nowClick];

        // 尚未选中己方棋子，或重选己方棋子
        if (prePiece <= 0 || !WChessBoardHelper.isSidePiece(prePiece, sdPlayer)) {
            if (WChessBoardHelper.isSidePiece(nowPiece, sdPlayer)) {
                this.selectChessPoint = nowClick;
                playPieceSound();
                return true;
            }
            return false;
        }
        if (WChessBoardHelper.isSidePiece(nowPiece, sdPlayer)) {
            this.selectChessPoint = nowClick;
            playPieceSound();
            return true;
        }

        // 尝试移动棋子（走子前备份局面用于消歧 SAN 计算，且须在 finishGame 前记录最后一手）
        int move = WChessPosition.MOVE(preClick, nowClick);
        if (!chessData.legalMove(move)) {
            return false;
        }
        WChessPosition beforeMove = new WChessPosition();
        beforeMove.fromFen(chessData.toFen());
        if (!chessData.makeMove(move)) {
            player.sendSystemMessage(Component.translatable("message.tuanzis_mod.cchess.check")
                    .withStyle(ChatFormatting.RED));
            if (this.level != null) {
                this.level.playSound(null, this.worldPosition, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS,
                        1.0F, 0.8F + this.level.getRandom().nextFloat() * 0.4F);
            }
            return false;
        }

        int pcMoved = chessData.squares[WChessPosition.DST(move)];
        if (chessData.captured() || WChessPosition.PIECE_TYPE(pcMoved) == WChessPosition.PIECE_PAWN) {
            chessData.setIrrev();
        }
        incrementTurnCount();
        this.selectChessPoint = nowClick;
        playPieceSound();

        boolean opponentInCheck = chessData.inCheck();
        boolean opponentNoMoves = chessData.isMate();
        String san = WChessNotation.formatSan(beforeMove, move, opponentInCheck, opponentNoMoves);
        recordMoveNotation(san);
        ModLog.debug(player, "【国际象棋】走棋: move=" + move + ", san=" + san + ", side=" + (isFirstSide ? "WHITE" : "BLACK")
                + ", inCheck=" + opponentInCheck + ", noMoves=" + opponentNoMoves);

        if (opponentNoMoves) {
            // 国际象棋必须区分将死（inCheck -> 胜）与逼和（!inCheck -> 和棋）
            if (opponentInCheck) {
                finishGame(isFirstSide ? BoardGameResult.FIRST_WIN : BoardGameResult.SECOND_WIN);
            } else {
                finishGame(BoardGameResult.DRAW_STALEMATE);
            }
        } else if (WChessBoardHelper.reachMoveLimit(chessData)) {
            finishGame(BoardGameResult.DRAW_MOVE_LIMIT);
        } else if (WChessBoardHelper.isRepeat(chessData)) {
            finishGame(BoardGameResult.DRAW_REPEAT);
        } else if (opponentInCheck && this.level != null) {
            this.level.playSound(null, this.worldPosition, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS,
                    0.9F, 1.2F);
        }
        return true;
    }

    private void playPieceSound() {
        if (this.level != null) {
            this.level.playSound(null, this.worldPosition, ModSounds.BOARD_GAME_PIECE, SoundSource.BLOCKS,
                    1.0F, 0.8F + this.level.getRandom().nextFloat() * 0.4F);
        }
    }

    @Override
    protected void saveBoardData(ValueOutput output) {
        output.putString(KEY_FEN, chessData.toFen());
        output.putInt(KEY_SELECT_POINT, selectChessPoint);
    }

    @Override
    protected void loadBoardData(ValueInput input) {
        String fen = input.getStringOr(KEY_FEN, WChessBoardHelper.INIT_FEN);
        this.chessData.fromFen(fen);
        this.selectChessPoint = input.getIntOr(KEY_SELECT_POINT, 0);
    }

    public WChessPosition getChessData() {
        return chessData;
    }

    public int getSelectChessPoint() {
        return selectChessPoint;
    }
}
