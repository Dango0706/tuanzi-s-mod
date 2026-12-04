package me.tuanzi.game.board.wchess;

import net.minecraft.world.phys.Vec3;

/**
 * 国际象棋棋盘坐标映射、阵营识别与规则判定辅助工具（适配白黑双玩家对战）。
 */
public final class WChessBoardHelper {
    public static final String INIT_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    private WChessBoardHelper() {
    }

    public static boolean isClickResetArea(Vec3 clickPos) {
        double x = clickPos.x;
        double z = clickPos.z;
        if (-0.25 < z && z < 0.25) {
            return (1.125 < x && x < 1.375) || (-1.375 < x && x < -1.125);
        }
        return false;
    }

    public static int getClickPosition(Vec3 clickPos) {
        double x = (clickPos.x + 1) / 0.25;
        double z = (clickPos.z + 1) / 0.25;
        if (x < 0 || z < 0) {
            return -1;
        }
        int xFloor = (int) Math.floor(x);
        int zFloor = (int) Math.floor(z);

        xFloor += WChessPosition.FILE_LEFT;
        zFloor += WChessPosition.RANK_TOP;
        if (xFloor >= WChessPosition.FILE_LEFT && xFloor <= WChessPosition.FILE_RIGHT
                && zFloor >= WChessPosition.RANK_TOP && zFloor <= WChessPosition.RANK_BOTTOM) {
            return WChessPosition.COORD_XY(xFloor, zFloor);
        }
        return -1;
    }

    public static boolean isWhite(byte piecesIndex) {
        return (piecesIndex & 8) == 8;
    }

    public static boolean isBlack(byte piecesIndex) {
        return (piecesIndex & 16) == 16;
    }

    /**
     * 判断指定棋子是否属于当前走子方（sdPlayer == 0 为白方，1 为黑方）
     */
    public static boolean isSidePiece(byte piecesIndex, int sdPlayer) {
        return sdPlayer == 0 ? isWhite(piecesIndex) : isBlack(piecesIndex);
    }

    public static boolean isWhiteTurn(WChessPosition position) {
        return position.sdPlayer == 0;
    }

    /**
     * 五十回合规则限制（50 回合 = 100 步半回合无吃子与移兵）
     */
    public static boolean reachMoveLimit(WChessPosition position) {
        return position.moveNum > (50 * 2);
    }

    /**
     * 三次重复局面判和
     */
    public static boolean isRepeat(WChessPosition position) {
        return position.isRep(2);
    }
}
