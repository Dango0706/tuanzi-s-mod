package me.tuanzi.game.board.record;

import me.tuanzi.game.board.wchess.WChessPosition;

import java.util.ArrayList;
import java.util.List;

/**
 * 国际象棋标准代数记谱法（SAN）格式化器。
 */
public final class WChessNotation {
    private WChessNotation() {
    }

    /**
     * 根据走子前局面与走子后的将军/无子可走状态生成标准 SAN 记谱（不修改传入局面）。
     */
    public static String formatSan(WChessPosition posBeforeMove, int move,
                                   boolean opponentInCheck, boolean opponentNoMoves) {
        if (posBeforeMove == null) {
            return "";
        }
        int sqSrc = WChessPosition.SRC(move);
        int sqDst = WChessPosition.DST(move);
        if (!WChessPosition.IN_BOARD(sqSrc) || !WChessPosition.IN_BOARD(sqDst)) {
            return "";
        }

        int sd = posBeforeMove.sdPlayer;
        int selfTag = WChessPosition.SIDE_TAG(sd);
        int pcSrc = posBeforeMove.squares[sqSrc];
        if ((pcSrc & selfTag) == 0) {
            return "";
        }
        int pieceType = pcSrc - selfTag;
        StringBuilder sb = new StringBuilder();

        // 1. 王车易位优先判断
        if (pieceType == WChessPosition.PIECE_KING
                && Math.abs(WChessPosition.FILE_X(sqDst) - WChessPosition.FILE_X(sqSrc)) == 2) {
            sb.append(WChessPosition.FILE_X(sqDst) > WChessPosition.FILE_X(sqSrc) ? "O-O" : "O-O-O");
        } else {
            boolean isCapture = posBeforeMove.squares[sqDst] != 0
                    || (pieceType == WChessPosition.PIECE_PAWN && sqDst == posBeforeMove.enPassantSquare());
            String dstStr = WChessPosition.SQUARE_STR(sqDst);

            if (pieceType == WChessPosition.PIECE_PAWN) {
                if (isCapture) {
                    sb.append(fileChar(sqSrc)).append('x');
                }
                sb.append(dstStr);
                if (WChessPosition.PAWN_PROMOTION(sqDst, sd)) {
                    // 当前规则引擎底线自动升后
                    sb.append("=Q");
                }
            } else {
                sb.append(pieceLetter(pieceType));
                sb.append(computeDisambiguation(posBeforeMove, pcSrc, sqSrc, sqDst));
                if (isCapture) {
                    sb.append('x');
                }
                sb.append(dstStr);
            }
        }

        if (opponentInCheck) {
            sb.append(opponentNoMoves ? '#' : '+');
        }
        return sb.toString();
    }

    private static String computeDisambiguation(WChessPosition posBeforeMove, int pcSrc, int sqSrc, int sqDst) {
        // 使用临时局面副本进行合法走子探测，绝不污染原局面与重复局面哈希栈
        WChessPosition probe = new WChessPosition();
        probe.fromFen(posBeforeMove.toFen());

        List<Integer> conflicts = new ArrayList<>();
        for (int sq = 0; sq < 128; sq++) {
            if (!WChessPosition.IN_BOARD(sq) || sq == sqSrc || probe.squares[sq] != pcSrc) {
                continue;
            }
            int altMove = WChessPosition.MOVE(sq, sqDst);
            if (probe.legalMove(altMove) && probe.makeMove(altMove)) {
                probe.undoMakeMove();
                conflicts.add(sq);
            }
        }
        if (conflicts.isEmpty()) {
            return "";
        }

        int srcFile = WChessPosition.FILE_X(sqSrc);
        int srcRank = WChessPosition.RANK_Y(sqSrc);
        boolean sameFile = false;
        boolean sameRank = false;
        for (int otherSq : conflicts) {
            if (WChessPosition.FILE_X(otherSq) == srcFile) {
                sameFile = true;
            }
            if (WChessPosition.RANK_Y(otherSq) == srcRank) {
                sameRank = true;
            }
        }

        if (!sameFile) {
            return String.valueOf(fileChar(sqSrc));
        }
        if (!sameRank) {
            return String.valueOf(rankChar(sqSrc));
        }
        return WChessPosition.SQUARE_STR(sqSrc);
    }

    private static char fileChar(int sq) {
        return (char) ('a' + WChessPosition.FILE_X(sq) - WChessPosition.FILE_LEFT);
    }

    private static char rankChar(int sq) {
        return (char) ('8' - WChessPosition.RANK_Y(sq) + WChessPosition.RANK_TOP);
    }

    private static char pieceLetter(int pieceType) {
        return switch (pieceType) {
            case WChessPosition.PIECE_KING -> 'K';
            case WChessPosition.PIECE_QUEEN -> 'Q';
            case WChessPosition.PIECE_ROOK -> 'R';
            case WChessPosition.PIECE_BISHOP -> 'B';
            case WChessPosition.PIECE_KNIGHT -> 'N';
            default -> '?';
        };
    }
}
