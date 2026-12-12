package me.tuanzi.game.board;

import me.tuanzi.game.board.gomoku.GomokuPoint;
import me.tuanzi.game.board.gomoku.GomokuRules;
import me.tuanzi.game.board.gomoku.GomokuStatue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class GomokuRulesTest {

    @Test
    @DisplayName("横、竖、正斜、反斜四个方向五连均可正确判胜")
    void testWinInAllDirections() {
        // 横向五连
        int[][] boardH = new int[15][15];
        for (int x = 3; x <= 6; x++) {
            assertEquals(GomokuStatue.IN_PROGRESS, GomokuRules.placePiece(boardH, x, 7, GomokuPoint.BLACK));
        }
        assertEquals(GomokuStatue.WIN, GomokuRules.placePiece(boardH, 7, 7, GomokuPoint.BLACK));

        // 纵向五连
        int[][] boardV = new int[15][15];
        for (int y = 0; y < 4; y++) {
            assertEquals(GomokuStatue.IN_PROGRESS, GomokuRules.placePiece(boardV, 5, y, GomokuPoint.WHITE));
        }
        assertEquals(GomokuStatue.WIN, GomokuRules.placePiece(boardV, 5, 4, GomokuPoint.WHITE));

        // 主对角线五连
        int[][] boardD1 = new int[15][15];
        for (int i = 0; i < 4; i++) {
            assertEquals(GomokuStatue.IN_PROGRESS, GomokuRules.placePiece(boardD1, 2 + i, 2 + i, GomokuPoint.BLACK));
        }
        assertEquals(GomokuStatue.WIN, GomokuRules.placePiece(boardD1, 6, 6, GomokuPoint.BLACK));

        // 副对角线五连
        int[][] boardD2 = new int[15][15];
        for (int i = 0; i < 4; i++) {
            assertEquals(GomokuStatue.IN_PROGRESS, GomokuRules.placePiece(boardD2, 10 - i, 2 + i, GomokuPoint.WHITE));
        }
        assertEquals(GomokuStatue.WIN, GomokuRules.placePiece(boardD2, 6, 6, GomokuPoint.WHITE));
    }

    @Test
    @DisplayName("重复落子与越界坐标应拒绝并返回 null")
    void testInvalidPlacementsRejected() {
        int[][] board = new int[15][15];
        assertNull(GomokuRules.placePiece(board, -1, 0, GomokuPoint.BLACK));
        assertNull(GomokuRules.placePiece(board, 15, 0, GomokuPoint.BLACK));
        assertNotNull(GomokuRules.placePiece(board, 7, 7, GomokuPoint.BLACK));
        assertNull(GomokuRules.placePiece(board, 7, 7, GomokuPoint.WHITE));
    }

    @Test
    @DisplayName("棋盘铺满且无五连时判定为和棋")
    void testFullBoardDraw() {
        int[][] board = new int[15][15];
        for (int x = 0; x < 15; x++) {
            boolean blackFirst = (x / 2) % 2 == 0;
            for (int y = 0; y < 15; y++) {
                if (x == 14 && y == 14) {
                    continue;
                }
                board[x][y] = blackFirst
                        ? (y % 2 == 0 ? GomokuPoint.BLACK : GomokuPoint.WHITE)
                        : (y % 2 == 0 ? GomokuPoint.WHITE : GomokuPoint.BLACK);
            }
        }
        int lastType = ((14 / 2) % 2 == 0) ? GomokuPoint.BLACK : GomokuPoint.WHITE;
        assertEquals(GomokuStatue.DRAW, GomokuRules.placePiece(board, 14, 14, lastType));
    }
}
