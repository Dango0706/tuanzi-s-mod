package me.tuanzi.block.board;

import me.tuanzi.game.board.BoardGameResult;
import me.tuanzi.game.board.BoardGameType;
import me.tuanzi.game.board.gomoku.GomokuPoint;
import me.tuanzi.game.board.gomoku.GomokuRules;
import me.tuanzi.game.board.gomoku.GomokuStatue;
import me.tuanzi.init.ModBlocks;
import me.tuanzi.init.ModSounds;
import me.tuanzi.util.ModLog;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 五子棋棋盘方块实体（黑方先手，白方后手）。
 */
public class GomokuBlockEntity extends AbstractBoardGameBlockEntity {
    private static final String KEY_CHESS_DATA_FLAT = "GomokuBoard";
    private static final String KEY_PLAYER_TURN = "GomokuFirstTurn";
    private static final String KEY_LATEST_X = "LatestX";
    private static final String KEY_LATEST_Y = "LatestY";
    private static final String KEY_LATEST_TYPE = "LatestType";

    private int[][] chessData = new int[GomokuRules.BOARD_SIZE][GomokuRules.BOARD_SIZE];
    private boolean firstSideTurn = true;
    private GomokuPoint latestChessPoint = GomokuPoint.NULL;

    public GomokuBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.GOMOKU_BLOCK_ENTITY, pos, state);
    }

    @Override
    public BoardGameType getGameType() {
        return BoardGameType.GOMOKU;
    }

    @Override
    protected void resetBoardData() {
        this.chessData = new int[GomokuRules.BOARD_SIZE][GomokuRules.BOARD_SIZE];
        this.firstSideTurn = true;
        this.latestChessPoint = GomokuPoint.NULL;
    }

    @Override
    public boolean isClickResetArea(Vec3 localHitPos, BoardPart part, Direction facing) {
        double x = localHitPos.x;
        double y = localHitPos.z;
        if (facing.getAxis() == Direction.Axis.Z) {
            if (part == BoardPart.RIGHT_UP) {
                return 0.5625 <= x && x <= 0.875 && 0.6875 <= y && y <= 1;
            }
            if (part == BoardPart.LEFT_DOWN) {
                return 0.125 <= x && x <= 0.4375 && 0 <= y && y <= 0.3125;
            }
        }
        if (facing.getAxis() == Direction.Axis.X) {
            if (part == BoardPart.LEFT_UP) {
                return 0.6875 <= x && x <= 1 && 0.125 <= y && y <= 0.4375;
            }
            if (part == BoardPart.RIGHT_DOWN) {
                return 0 <= x && x <= 0.3125 && 0.5625 <= y && y <= 0.875;
            }
        }
        return false;
    }

    @Override
    public boolean isFirstSideTurn() {
        return firstSideTurn;
    }

    @Override
    protected boolean handleBoardClick(ServerPlayer player, boolean isFirstSide, Vec3 localHitPos, BoardPart part, Direction facing) {
        int[] clickPos = getChessPos(localHitPos.x, localHitPos.z, part);
        if (clickPos == null) {
            return false;
        }
        int pieceType = isFirstSide ? GomokuPoint.BLACK : GomokuPoint.WHITE;
        GomokuStatue statue = GomokuRules.placePiece(chessData, clickPos[0], clickPos[1], pieceType);
        if (statue == null) {
            return false;
        }

        this.latestChessPoint = new GomokuPoint(clickPos[0], clickPos[1], pieceType);
        incrementTurnCount();
        recordMoveNotation(clickPos[0] + "," + clickPos[1]);
        if (this.level != null) {
            this.level.playSound(null, this.worldPosition, ModSounds.BOARD_GAME_PIECE, SoundSource.BLOCKS,
                    1.0F, 0.8F + this.level.getRandom().nextFloat() * 0.4F);
        }

        ModLog.debug(player, "【五子棋】落子: pos=(" + clickPos[0] + "," + clickPos[1] + "), side="
                + (isFirstSide ? "BLACK" : "WHITE") + ", statue=" + statue);

        if (statue == GomokuStatue.WIN) {
            finishGame(isFirstSide ? BoardGameResult.FIRST_WIN : BoardGameResult.SECOND_WIN);
        } else if (statue == GomokuStatue.DRAW) {
            finishGame(BoardGameResult.DRAW_FULL);
        } else {
            this.firstSideTurn = !this.firstSideTurn;
        }
        return true;
    }

    @Nullable
    public static int[] getChessPos(double x, double y, BoardPart part) {
        return switch (part) {
            case LEFT_UP -> getData(x, y, 0.505, 0.505, 0.54, 0.54, 0, 0);
            case UP -> getData(x, y, 0.037, 0.505, 0.08, 0.54, 4, 0);
            case RIGHT_UP -> getData(x, y, -0.037, 0.505, -0.01, 0.54, 11, 0);
            case LEFT_CENTER -> getData(x, y, 0.505, 0.037, 0.54, 0.07, 0, 4);
            case CENTER -> getData(x, y, 0.037, 0.037, 0.08, 0.07, 4, 4);
            case RIGHT_CENTER -> getData(x, y, -0.037, 0.037, -0.01, 0.07, 11, 4);
            case LEFT_DOWN -> getData(x, y, 0.505, 0, 0.54, 0, 0, 11);
            case DOWN -> getData(x, y, 0.037, 0, 0.08, 0, 4, 11);
            case RIGHT_DOWN -> getData(x, y, -0.037, 0, -0.01, 0, 11, 11);
        };
    }

    @Nullable
    private static int[] getData(double x, double y, double xOffset, double yOffset,
                                 double xStartOffset, double yStartOffset, int xIndexOffset, int yIndexOffset) {
        int xIndex = (int) ((x - xOffset) / 0.1316);
        int yIndex = (int) ((y - yOffset) / 0.1316);
        double xStart = xStartOffset + xIndex * 0.1316;
        double xEnd = xStart + 0.07;
        double yStart = yStartOffset + yIndex * 0.1316;
        double yEnd = yStart + 0.07;
        xIndex += xIndexOffset;
        yIndex += yIndexOffset;
        boolean checkIndex = 0 <= xIndex && xIndex <= 14 && 0 <= yIndex && yIndex <= 14;
        boolean checkClick = xStart < x && x < xEnd && yStart < y && y < yEnd;
        if (checkIndex && checkClick) {
            return new int[]{xIndex, yIndex};
        }
        return null;
    }

    @Override
    protected void saveBoardData(ValueOutput output) {
        int[] flat = new int[GomokuRules.BOARD_SIZE * GomokuRules.BOARD_SIZE];
        for (int x = 0; x < GomokuRules.BOARD_SIZE; x++) {
            System.arraycopy(chessData[x], 0, flat, x * GomokuRules.BOARD_SIZE, GomokuRules.BOARD_SIZE);
        }
        output.putIntArray(KEY_CHESS_DATA_FLAT, flat);
        output.putBoolean(KEY_PLAYER_TURN, firstSideTurn);
        output.putInt(KEY_LATEST_X, latestChessPoint.x);
        output.putInt(KEY_LATEST_Y, latestChessPoint.y);
        output.putInt(KEY_LATEST_TYPE, latestChessPoint.type);
    }

    @Override
    protected void loadBoardData(ValueInput input) {
        this.chessData = new int[GomokuRules.BOARD_SIZE][GomokuRules.BOARD_SIZE];
        input.getIntArray(KEY_CHESS_DATA_FLAT).ifPresent(flat -> {
            int max = Math.min(flat.length, GomokuRules.BOARD_SIZE * GomokuRules.BOARD_SIZE);
            for (int i = 0; i < max; i++) {
                this.chessData[i / GomokuRules.BOARD_SIZE][i % GomokuRules.BOARD_SIZE] = flat[i];
            }
        });
        this.firstSideTurn = input.getBooleanOr(KEY_PLAYER_TURN, true);
        int lx = input.getIntOr(KEY_LATEST_X, -1);
        int ly = input.getIntOr(KEY_LATEST_Y, -1);
        int lt = input.getIntOr(KEY_LATEST_TYPE, GomokuPoint.EMPTY);
        this.latestChessPoint = (lx >= 0 && ly >= 0) ? new GomokuPoint(lx, ly, lt) : GomokuPoint.NULL;
    }

    public int[][] getChessData() {
        return chessData;
    }

    public GomokuPoint getLatestChessPoint() {
        return latestChessPoint;
    }
}
