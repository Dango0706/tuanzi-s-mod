package me.tuanzi.game.board;

import me.tuanzi.game.board.cchess.CChessBoardHelper;
import me.tuanzi.game.board.cchess.CChessPosition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CChessPositionTest {

    @Test
    @DisplayName("初始局面 FEN 编解码及双方先后手合法走棋校验")
    void testInitialFenAndAlternatingSides() {
        CChessPosition pos = new CChessPosition();
        pos.fromFen(CChessBoardHelper.INIT_FEN);
        assertEquals(0, pos.sdPlayer);
        assertEquals("rnbakabnr/9/1c5c1/p1p1p1p1p/9/9/P1P1P1P1P/1C5C1/9/RNBAKABNR w", pos.toFen());

        // 红方炮二平五 (x=10, y=10 -> x=7, y=10)
        int redCannonSrc = CChessPosition.COORD_XY(10, 10);
        int redCannonDst = CChessPosition.COORD_XY(7, 10);
        int redMove = CChessPosition.MOVE(redCannonSrc, redCannonDst);
        assertTrue(pos.legalMove(redMove));
        assertTrue(pos.makeMove(redMove));
        assertEquals(1, pos.sdPlayer);

        // 黑方马 8 进 7 (x=10, y=3 -> x=9, y=5)
        int blackKnightSrc = CChessPosition.COORD_XY(10, 3);
        int blackKnightDst = CChessPosition.COORD_XY(9, 5);
        int blackMove = CChessPosition.MOVE(blackKnightSrc, blackKnightDst);
        assertTrue(pos.legalMove(blackMove));
        assertTrue(pos.makeMove(blackMove));
        assertEquals(0, pos.sdPlayer);
    }

    @Test
    @DisplayName("将帅不能照面且禁止送将")
    void testFlyingGeneralForbidden() {
        CChessPosition pos = new CChessPosition();
        // 红帅(e1 -> x=7,y=12), 黑将(e10 -> x=7,y=3), 中间只有一门红仕在 e2(x=7,y=11)阻挡
        pos.fromFen("4k4/9/9/9/9/9/9/9/4A4/4K4 w");
        int advisorSrc = CChessPosition.COORD_XY(7, 11);
        int advisorDst = CChessPosition.COORD_XY(6, 12);
        int mv = CChessPosition.MOVE(advisorSrc, advisorDst);
        assertTrue(pos.legalMove(mv));
        // 移开中仕会导致将帅照面，makeMove 必须拦截并返回 false
        assertFalse(pos.makeMove(mv));
    }

    @Test
    @DisplayName("双车错将死局面应判定 isMate() 为 true")
    void testCheckmateDetection() {
        CChessPosition pos = new CChessPosition();
        // 黑将位于九宫顶中(7,3)，红车在(3,3)将军、另一红车在(3,4)封锁下线，黑方无解
        pos.fromFen("R3k4/R8/9/9/9/9/9/9/9/4K4 b");
        assertTrue(pos.inCheck());
        assertTrue(pos.isMate());
    }

    @Test
    @DisplayName("连续不吃子超过 60 步触发自然限着")
    void testMoveNumberLimit() {
        CChessPosition pos = new CChessPosition();
        pos.fromFen("3aka3/9/9/9/9/9/9/9/9/3AKA3 w");
        pos.moveNum = 61;
        assertTrue(CChessBoardHelper.reachMoveLimit(pos));
    }
}
