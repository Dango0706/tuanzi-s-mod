package me.tuanzi.game.board;

import me.tuanzi.game.board.ai.CChessAiService;
import me.tuanzi.game.board.ai.GomokuAiService;
import me.tuanzi.game.board.ai.WChessAiService;
import me.tuanzi.game.board.gomoku.GomokuPoint;
import me.tuanzi.game.board.gomoku.GomokuRules;
import me.tuanzi.game.board.gomoku.GomokuStatue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class BoardGameAiInterfaceTest {

    @Test
    @DisplayName("验证三类棋类 AI 预留接口契约可正常接入")
    void testAiInterfacesContract() {
        GomokuAiService gomokuAi = new GomokuAiService() {
            @Override
            public GomokuPoint getPoint(int[][] chessData, GomokuPoint point) {
                return new GomokuPoint(7, 7, GomokuPoint.WHITE);
            }

            @Override
            public GomokuStatue getStatue(int[][] chessData, GomokuPoint point) {
                return GomokuRules.getStatue(chessData, point);
            }
        };
        assertEquals(new GomokuPoint(7, 7, GomokuPoint.WHITE), gomokuAi.computeBestMove(new int[15][15], false));

        CChessAiService cchessAi = (fen, maxDepth) -> 1234;
        assertEquals(1234, cchessAi.computeBestMove("rnbakabnr/9/1c5c1/p1p1p1p1p/9/9/P1P1P1P1P/1C5C1/9/RNBAKABNR w", true));

        WChessAiService wchessAi = (fen, maxDepth) -> 5678;
        assertEquals(5678, wchessAi.computeBestMove("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq -", false));
    }
}
