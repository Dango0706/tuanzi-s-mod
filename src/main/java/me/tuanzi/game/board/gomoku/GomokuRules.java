package me.tuanzi.game.board.gomoku;

/**
 * 五子棋核心规则与胜负判定（无 AI 实现）。
 */
public final class GomokuRules {
    public static final int BOARD_SIZE = 15;
    private static final int[][] DIRECTIONS = {
            {1, 0},  // 横轴
            {0, 1},  // 纵轴
            {1, 1},  // 主对角线
            {1, -1}  // 副对角线
    };

    private GomokuRules() {
    }

    /**
     * 检查坐标是否在 15×15 棋盘范围内
     */
    public static boolean isValidCoord(int x, int y) {
        return x >= 0 && x < BOARD_SIZE && y >= 0 && y < BOARD_SIZE;
    }

    /**
     * 判断指定位置是否可以合法落子
     */
    public static boolean canPlacePiece(int[][] chessData, int x, int y, int type) {
        if (chessData == null || !isValidCoord(x, y)) {
            return false;
        }
        if (type != GomokuPoint.BLACK && type != GomokuPoint.WHITE) {
            return false;
        }
        return chessData[x][y] == GomokuPoint.EMPTY;
    }

    /**
     * 尝试在棋盘上落子，若合法则写入并返回最新棋局状态；不合法则返回 null。
     */
    public static GomokuStatue placePiece(int[][] chessData, int x, int y, int type) {
        if (!canPlacePiece(chessData, x, y, type)) {
            return null;
        }
        chessData[x][y] = type;
        return getStatue(chessData, new GomokuPoint(x, y, type));
    }

    /**
     * 根据最新落子点位判断棋局状态（五连胜 / 满盘和棋 / 继续）。
     */
    public static GomokuStatue getStatue(int[][] chessData, GomokuPoint point) {
        if (chessData == null || point == null || !isValidCoord(point.x, point.y) || point.type == GomokuPoint.EMPTY) {
            return GomokuStatue.IN_PROGRESS;
        }
        int cols = chessData.length;
        int rows = chessData[0].length;
        int x = point.x;
        int y = point.y;
        int type = point.type;

        for (int[] dir : DIRECTIONS) {
            int count = 1;
            int dx = dir[0];
            int dy = dir[1];
            for (int step = 1; step < 5; step++) {
                int nx = x - dx * step;
                int ny = y - dy * step;
                if (nx < 0 || nx >= cols || ny < 0 || ny >= rows || chessData[nx][ny] != type) {
                    break;
                }
                if (++count >= 5) {
                    return GomokuStatue.WIN;
                }
            }
            for (int step = 1; step < 5; step++) {
                int nx = x + dx * step;
                int ny = y + dy * step;
                if (nx < 0 || nx >= cols || ny < 0 || ny >= rows || chessData[nx][ny] != type) {
                    break;
                }
                if (++count >= 5) {
                    return GomokuStatue.WIN;
                }
            }
        }

        for (int[] chessDatum : chessData) {
            for (int j = 0; j < rows; j++) {
                if (chessDatum[j] == GomokuPoint.EMPTY) {
                    return GomokuStatue.IN_PROGRESS;
                }
            }
        }
        return GomokuStatue.DRAW;
    }
}
