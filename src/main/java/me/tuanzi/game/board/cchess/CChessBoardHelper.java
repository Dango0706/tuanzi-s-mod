package me.tuanzi.game.board.cchess;

import net.minecraft.world.phys.Vec3;

/**
 * 中国象棋棋盘坐标映射、阵营识别与规则判定辅助工具（适配红黑双玩家对战）。
 */
public final class CChessBoardHelper {
    public static final String INIT_FEN = "rnbakabnr/9/1c5c1/p1p1p1p1p/9/9/P1P1P1P1P/1C5C1/9/RNBAKABNR w";

    private CChessBoardHelper() {
    }

    public static boolean isClickResetArea(Vec3 clickPos) {
        double x = clickPos.x;
        double z = clickPos.z;
        if (1.199 < x && x < 1.431) {
            return (0.464 < z && z < 1.061) || (-1.061 < z && z < -0.464);
        }
        return false;
    }

    public static int getClickPosition(Vec3 clickPos) {
        double x = (clickPos.x + 1.365) / 0.304;
        double z = (clickPos.z + 1.370) / 0.304;
        int xRound = (int) Math.round(x);
        int zRound = (int) Math.round(z);
        double xAbs = Math.abs(xRound - x);
        double zAbs = Math.abs(zRound - z);

        if (xAbs < 0.3 && zAbs < 0.3) {
            xRound += CChessPosition.FILE_LEFT;
            zRound += CChessPosition.RANK_TOP;
            if (xRound >= CChessPosition.FILE_LEFT && xRound <= CChessPosition.FILE_RIGHT
                    && zRound >= CChessPosition.RANK_TOP && zRound <= CChessPosition.RANK_BOTTOM) {
                return CChessPosition.COORD_XY(xRound, zRound);
            }
        }
        return -1;
    }

    public static boolean isRed(byte piecesIndex) {
        return (piecesIndex & 8) == 8;
    }

    public static boolean isBlack(byte piecesIndex) {
        return (piecesIndex & 16) == 16;
    }

    /**
     * 判断指定棋子是否属于当前走子方（sdPlayer == 0 为红方，1 为黑方）
     */
    public static boolean isSidePiece(byte piecesIndex, int sdPlayer) {
        return sdPlayer == 0 ? isRed(piecesIndex) : isBlack(piecesIndex);
    }

    public static boolean isRedTurn(CChessPosition position) {
        return position.sdPlayer == 0;
    }

    /**
     * 六十回合自然限着（60 个半回合无吃子）
     */
    public static boolean reachMoveLimit(CChessPosition position) {
        return position.moveNum > 60;
    }

    /**
     * 三回合长打判重
     */
    public static boolean isRepeat(CChessPosition position) {
        return position.repStatus(3) > 0;
    }
}
