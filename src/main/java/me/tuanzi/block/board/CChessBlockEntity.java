package me.tuanzi.block.board;

import me.tuanzi.game.board.BoardGameResult;
import me.tuanzi.game.board.BoardGameType;
import me.tuanzi.game.board.cchess.CChessBoardHelper;
import me.tuanzi.game.board.cchess.CChessPosition;
import me.tuanzi.game.board.record.CChessNotation;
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
 * 中国象棋棋盘方块实体（红方先手，黑方后手）。
 */
public class CChessBlockEntity extends AbstractBoardGameBlockEntity {
    private static final String KEY_FEN = "CChessFen";
    private static final String KEY_SELECT_POINT = "CChessSelectPoint";

    private final CChessPosition chessData;
    private int selectChessPoint = 0;

    public CChessBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.CCHESS_BLOCK_ENTITY, pos, state);
        this.chessData = new CChessPosition();
        this.chessData.fromFen(CChessBoardHelper.INIT_FEN);
    }

    @Override
    public BoardGameType getGameType() {
        return BoardGameType.CCHESS;
    }

    @Override
    protected void resetBoardData() {
        this.chessData.fromFen(CChessBoardHelper.INIT_FEN);
        this.selectChessPoint = 0;
    }

    private Vec3 toRotatedClickPos(Vec3 localHitPos, BoardPart part, Direction facing) {
        return localHitPos
                .add(part.getPosX() - 0.5, 0, part.getPosY() - 0.5)
                .yRot(facing.toYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    public boolean isClickResetArea(Vec3 localHitPos, BoardPart part, Direction facing) {
        return CChessBoardHelper.isClickResetArea(toRotatedClickPos(localHitPos, part, facing));
    }

    @Override
    public boolean isFirstSideTurn() {
        return CChessBoardHelper.isRedTurn(this.chessData);
    }

    @Override
    protected boolean handleBoardClick(ServerPlayer player, boolean isFirstSide, Vec3 localHitPos, BoardPart part, Direction facing) {
        Vec3 clickPos = toRotatedClickPos(localHitPos, part, facing);
        int nowClick = CChessBoardHelper.getClickPosition(clickPos);
        if (nowClick < 0 || !CChessPosition.IN_BOARD(nowClick)) {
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

        // 尚未选中己方棋子，或当前点击的是己方棋子（选子 / 改选）
        if (prePiece <= 0 || !CChessBoardHelper.isSidePiece(prePiece, sdPlayer)) {
            if (CChessBoardHelper.isSidePiece(nowPiece, sdPlayer)) {
                this.selectChessPoint = nowClick;
                playPieceSound();
                return true;
            }
            return false;
        }
        if (CChessBoardHelper.isSidePiece(nowPiece, sdPlayer)) {
            this.selectChessPoint = nowClick;
            playPieceSound();
            return true;
        }

        // 尝试移动棋子（先基于走子前局面计算中文纵线记谱，走子确认合法后再入库）
        int move = CChessPosition.MOVE(preClick, nowClick);
        if (!chessData.legalMove(move)) {
            return false;
        }
        String notation = CChessNotation.formatChinese(chessData, move);
        if (!chessData.makeMove(move)) {
            // 己方应将未解或导致送将
            player.sendSystemMessage(Component.translatable("message.tuanzis_mod.cchess.check")
                    .withStyle(ChatFormatting.RED));
            if (this.level != null) {
                this.level.playSound(null, this.worldPosition, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS,
                        1.0F, 0.8F + this.level.getRandom().nextFloat() * 0.4F);
            }
            return false;
        }

        if (chessData.captured()) {
            chessData.setIrrev();
        }
        incrementTurnCount();
        recordMoveNotation(notation);
        this.selectChessPoint = nowClick;
        playPieceSound();

        boolean opponentInCheck = chessData.inCheck();
        boolean opponentMated = chessData.isMate();
        ModLog.debug(player, "【象棋】走棋: move=" + move + ", side=" + (isFirstSide ? "RED" : "BLACK")
                + ", inCheck=" + opponentInCheck + ", isMate=" + opponentMated);

        if (opponentMated) {
            // 象棋中无子可走（含将死与困毙）均判移动方胜
            finishGame(isFirstSide ? BoardGameResult.FIRST_WIN : BoardGameResult.SECOND_WIN);
        } else if (CChessBoardHelper.reachMoveLimit(chessData)) {
            finishGame(BoardGameResult.DRAW_MOVE_LIMIT);
        } else if (CChessBoardHelper.isRepeat(chessData)) {
            finishGame(BoardGameResult.DRAW_REPEAT);
        } else if (opponentInCheck && this.level != null) {
            // 将军提示音效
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
        String fen = input.getStringOr(KEY_FEN, CChessBoardHelper.INIT_FEN);
        this.chessData.fromFen(fen);
        this.selectChessPoint = input.getIntOr(KEY_SELECT_POINT, 0);
    }

    public CChessPosition getChessData() {
        return chessData;
    }

    public int getSelectChessPoint() {
        return selectChessPoint;
    }
}
