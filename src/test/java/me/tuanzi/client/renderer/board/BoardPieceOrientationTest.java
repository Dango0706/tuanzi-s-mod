package me.tuanzi.client.renderer.board;

import me.tuanzi.game.board.cchess.CChessBoardHelper;
import me.tuanzi.game.board.cchess.CChessPosition;
import me.tuanzi.game.board.wchess.WChessBoardHelper;
import me.tuanzi.game.board.wchess.WChessPosition;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 象棋与国际象棋棋子朝向随回合旋转矩阵及回合状态切换单元测试。
 */
class BoardPieceOrientationTest {

    private static final float EPS = 1e-5F;

    @Test
    @DisplayName("先手回合时棋子矩阵与法线矩阵保持默认朝向不变")
    void testFirstSideTurnKeepsDefaultOrientation() {
        Matrix4f cellPose = new Matrix4f().translate(0.608F, 1.625F, -0.912F);
        Matrix3f baseNormal = new Matrix3f().identity();

        Matrix4f piecePose = BoardTextRenderer.createPiecePose(cellPose, true);
        Matrix3f pieceNorm = BoardTextRenderer.createPieceNormal(baseNormal, true);

        Vector3f localTopRight = new Vector3f(0.1F, 0.0F, 0.1F).mulPosition(piecePose);
        assertEquals(0.708F, localTopRight.x, EPS);
        assertEquals(1.625F, localTopRight.y, EPS);
        assertEquals(-0.812F, localTopRight.z, EPS);

        Vector3f normalDir = new Vector3f(0.0F, 0.0F, 1.0F).mul(pieceNorm);
        assertEquals(0.0F, normalDir.x, EPS);
        assertEquals(0.0F, normalDir.y, EPS);
        assertEquals(1.0F, normalDir.z, EPS);

        // 不应修改传入矩阵
        assertEquals(0.608F, cellPose.m30(), EPS);
    }

    @Test
    @DisplayName("后手(执黑)回合时棋子围绕自身中心原地旋转180度且格子位置不变")
    void testSecondSideTurnRotates180InPlace() {
        Matrix4f cellPose = new Matrix4f().translate(0.608F, 1.625F, -0.912F);
        Matrix3f baseNormal = new Matrix3f().identity();

        Matrix4f piecePose = BoardTextRenderer.createPiecePose(cellPose, false);
        Matrix3f pieceNorm = BoardTextRenderer.createPieceNormal(baseNormal, false);

        // 格子中心 (0, 0, 0) 位置必须保持不动
        Vector3f center = new Vector3f(0.0F, 0.0F, 0.0F).mulPosition(piecePose);
        assertEquals(0.608F, center.x, EPS);
        assertEquals(1.625F, center.y, EPS);
        assertEquals(-0.912F, center.z, EPS);

        // 棋子局部 (+0.1, 0, +0.1) 应水平旋转 180° 到 (-0.1, 0, -0.1)
        Vector3f rotatedCorner = new Vector3f(0.1F, 0.0F, 0.1F).mulPosition(piecePose);
        assertEquals(0.508F, rotatedCorner.x, EPS);
        assertEquals(1.625F, rotatedCorner.y, EPS);
        assertEquals(-1.012F, rotatedCorner.z, EPS);

        // 法线同步水平旋转 180°
        Vector3f normalDir = new Vector3f(0.0F, 0.0F, 1.0F).mul(pieceNorm);
        assertEquals(0.0F, normalDir.x, EPS);
        assertEquals(0.0F, normalDir.y, EPS);
        assertEquals(-1.0F, normalDir.z, EPS);

        // 不应修改传入矩阵
        Vector3f untouched = new Vector3f(0.1F, 0.0F, 0.1F).mulPosition(cellPose);
        assertEquals(0.708F, untouched.x, EPS);
    }

    @Test
    @DisplayName("中国象棋与国际象棋走子后先/后手回合标记应严格交替")
    void testTurnHelperAlternation() {
        CChessPosition cchess = new CChessPosition();
        cchess.fromFen(CChessBoardHelper.INIT_FEN);
        assertTrue(CChessBoardHelper.isRedTurn(cchess));

        int cMove = CChessPosition.MOVE(CChessPosition.COORD_XY(10, 10), CChessPosition.COORD_XY(7, 10));
        assertTrue(cchess.makeMove(cMove));
        assertFalse(CChessBoardHelper.isRedTurn(cchess));

        WChessPosition wchess = new WChessPosition();
        wchess.fromFen(WChessBoardHelper.INIT_FEN);
        assertTrue(WChessBoardHelper.isWhiteTurn(wchess));

        // 白方 e2 -> e4 (x=8, y=6 -> x=8, y=4)
        int wMove = WChessPosition.MOVE(WChessPosition.COORD_XY(8, 6), WChessPosition.COORD_XY(8, 4));
        assertTrue(wchess.legalMove(wMove));
        assertTrue(wchess.makeMove(wMove));
        assertFalse(WChessBoardHelper.isWhiteTurn(wchess));
    }
}
