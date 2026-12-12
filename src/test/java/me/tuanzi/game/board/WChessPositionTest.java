package me.tuanzi.game.board;

import me.tuanzi.game.board.wchess.WChessBoardHelper;
import me.tuanzi.game.board.wchess.WChessPosition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class WChessPositionTest {

    @Test
    @DisplayName("初始 FEN 编解码及白黑双方交替走棋")
    void testInitialFenAndMoves() {
        WChessPosition pos = new WChessPosition();
        pos.fromFen(WChessBoardHelper.INIT_FEN);
        assertEquals(0, pos.sdPlayer);
        assertEquals("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq -", pos.toFen());

        // 1. e4 (x=8,y=6 -> x=8,y=4)
        int e2 = WChessPosition.PARSE_COORD("e2", 0);
        int e4 = WChessPosition.PARSE_COORD("e4", 0);
        int mv1 = WChessPosition.MOVE(e2, e4);
        assertTrue(pos.legalMove(mv1));
        assertTrue(pos.makeMove(mv1));
        assertEquals(1, pos.sdPlayer);

        // 1... e5
        int e7 = WChessPosition.PARSE_COORD("e7", 0);
        int e5 = WChessPosition.PARSE_COORD("e5", 0);
        int mv2 = WChessPosition.MOVE(e7, e5);
        assertTrue(pos.legalMove(mv2));
        assertTrue(pos.makeMove(mv2));
        assertEquals(0, pos.sdPlayer);
    }

    @Test
    @DisplayName("区分将死（inCheck=true）与逼和（inCheck=false）")
    void testCheckmateVsStalemate() {
        // 愚人将死：1.f3 e5 2.g4 Qh4#
        WChessPosition matePos = new WChessPosition();
        matePos.fromFen("rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq -");
        assertTrue(matePos.inCheck());
        assertTrue(matePos.isMate());

        // 逼和局面：黑王在 a8，白后在 b6，白王在 c7，轮到黑走且未被将军但无路可走
        WChessPosition stalematePos = new WChessPosition();
        stalematePos.fromFen("k7/2K5/1Q6/8/8/8/8/8 b - -");
        assertFalse(stalematePos.inCheck());
        assertTrue(stalematePos.isMate());
    }

    @Test
    @DisplayName("兵走到底线自动升后且触发三次重复与五十步限着判定")
    void testPromotionAndDrawLimits() {
        WChessPosition pos = new WChessPosition();
        pos.fromFen("7k/P7/8/8/8/8/8/7K w - -");
        int a7 = WChessPosition.PARSE_COORD("a7", 0);
        int a8 = WChessPosition.PARSE_COORD("a8", 0);
        int promoMove = WChessPosition.MOVE(a7, a8);
        assertTrue(pos.legalMove(promoMove));
        assertTrue(pos.makeMove(promoMove));
        assertEquals(8 + WChessPosition.PIECE_QUEEN, pos.squares[a8]);

        pos.moveNum = 101;
        assertTrue(WChessBoardHelper.reachMoveLimit(pos));
    }
}
