package me.tuanzi.game.board.record;

import me.tuanzi.game.board.cchess.CChessPosition;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 中国象棋中文纵线记谱格式化器（输出如 炮二平五、马８进７、前车进一 等规范中文着法）。
 */
public final class CChessNotation {
    private static final String RED_DIGITS = "一二三四五六七八九";
    private static final String BLACK_DIGITS = "１２３４５６７８９";

    private CChessNotation() {
    }

    /**
     * 根据走子前局面与走子编码生成中国象棋中文纵线记谱。本方法只读传入局面，不修改任何字段。
     */
    public static String formatChinese(CChessPosition posBeforeMove, int move) {
        if (posBeforeMove == null) {
            return "";
        }
        int sqSrc = CChessPosition.SRC(move);
        int sqDst = CChessPosition.DST(move);
        if (!CChessPosition.IN_BOARD(sqSrc) || !CChessPosition.IN_BOARD(sqDst)) {
            return "";
        }

        int sd = posBeforeMove.sdPlayer;
        int selfTag = CChessPosition.SIDE_TAG(sd);
        int pcSrc = posBeforeMove.squares[sqSrc];
        if ((pcSrc & selfTag) == 0) {
            return "";
        }
        int pieceType = pcSrc - selfTag;

        int srcX = CChessPosition.FILE_X(sqSrc) - CChessPosition.FILE_LEFT;
        int srcY = CChessPosition.RANK_Y(sqSrc) - CChessPosition.RANK_TOP;
        int dstX = CChessPosition.FILE_X(sqDst) - CChessPosition.FILE_LEFT;
        int dstY = CChessPosition.RANK_Y(sqDst) - CChessPosition.RANK_TOP;

        int srcFileNum = toSideFileNumber(sd, srcX);
        int dstFileNum = toSideFileNumber(sd, dstX);
        String pieceName = pieceName(sd, pieceType);

        // 1. 生成首段（棋子定位与同列多子消歧）
        String prefix = buildPiecePrefix(posBeforeMove, sd, pcSrc, pieceType, pieceName, srcX, srcY, srcFileNum);

        // 2. 生成动作与目标字（平 / 进 / 退）
        String actionAndTarget = buildActionAndTarget(sd, pieceType, srcY, dstY, dstFileNum);
        return prefix + actionAndTarget;
    }

    private static String buildPiecePrefix(CChessPosition pos, int sd, int pcSrc, int pieceType,
                                           String pieceName, int srcX, int srcY, int srcFileNum) {
        if (pieceType == CChessPosition.PIECE_KING
                || pieceType == CChessPosition.PIECE_ADVISOR
                || pieceType == CChessPosition.PIECE_BISHOP) {
            return pieceName + formatDigit(sd, srcFileNum);
        }

        List<Integer> sameFileYs = collectPieceYsInFile(pos, sd, pcSrc, srcX);
        if (sameFileYs.size() <= 1) {
            return pieceName + formatDigit(sd, srcFileNum);
        }

        int index = sameFileYs.indexOf(srcY);
        int count = sameFileYs.size();
        String disambig;
        if (count == 2) {
            disambig = index == 0 ? "前" : "后";
        } else if (count == 3) {
            disambig = switch (index) {
                case 0 -> "前";
                case 1 -> "中";
                default -> "后";
            };
        } else {
            // 4 或 5 个兵/卒同列，从前到后依次记 一~五（红）/ 1~5（黑）
            disambig = String.valueOf(formatDigit(sd, index + 1));
        }

        // 若多列同时出现 >=2 个同方兵/卒，以“位序 + 原纵线号”替代棋子名，避免混同（如 前五平四）
        if (pieceType == CChessPosition.PIECE_PAWN && hasAnotherMultiPawnFile(pos, sd, pcSrc, srcX)) {
            return disambig + formatDigit(sd, srcFileNum);
        }
        return disambig + pieceName;
    }

    private static List<Integer> collectPieceYsInFile(CChessPosition pos, int sd, int pcSrc, int fileIndex) {
        List<Integer> ys = new ArrayList<>();
        int boardX = fileIndex + CChessPosition.FILE_LEFT;
        for (int y = 0; y < 10; y++) {
            int sq = CChessPosition.COORD_XY(boardX, y + CChessPosition.RANK_TOP);
            if (pos.squares[sq] == pcSrc) {
                ys.add(y);
            }
        }
        // “前”指靠近敌阵的方向：红方向上（y 更小），黑方向下（y 更大）
        if (sd == 0) {
            ys.sort(Comparator.naturalOrder());
        } else {
            ys.sort(Comparator.reverseOrder());
        }
        return ys;
    }

    private static boolean hasAnotherMultiPawnFile(CChessPosition pos, int sd, int pcSrc, int currentFile) {
        for (int x = 0; x < 9; x++) {
            if (x == currentFile) {
                continue;
            }
            if (collectPieceYsInFile(pos, sd, pcSrc, x).size() >= 2) {
                return true;
            }
        }
        return false;
    }

    private static String buildActionAndTarget(int sd, int pieceType, int srcY, int dstY, int dstFileNum) {
        if (dstY == srcY) {
            return "平" + formatDigit(sd, dstFileNum);
        }
        boolean forward = (sd == 0) ? (dstY < srcY) : (dstY > srcY);
        String action = forward ? "进" : "退";

        boolean diagonalMover = pieceType == CChessPosition.PIECE_ADVISOR
                || pieceType == CChessPosition.PIECE_BISHOP
                || pieceType == CChessPosition.PIECE_KNIGHT;
        int targetNum = diagonalMover ? dstFileNum : Math.abs(dstY - srcY);
        return action + formatDigit(sd, targetNum);
    }

    private static int toSideFileNumber(int sd, int fileIndex) {
        return sd == 0 ? (9 - fileIndex) : (fileIndex + 1);
    }

    private static char formatDigit(int sd, int num) {
        if (num < 1 || num > 9) {
            return '?';
        }
        return sd == 0 ? RED_DIGITS.charAt(num - 1) : BLACK_DIGITS.charAt(num - 1);
    }

    private static String pieceName(int sd, int pieceType) {
        return switch (pieceType) {
            case CChessPosition.PIECE_KING -> sd == 0 ? "帅" : "将";
            case CChessPosition.PIECE_ADVISOR -> sd == 0 ? "仕" : "士";
            case CChessPosition.PIECE_BISHOP -> sd == 0 ? "相" : "象";
            case CChessPosition.PIECE_KNIGHT -> "马";
            case CChessPosition.PIECE_ROOK -> "车";
            case CChessPosition.PIECE_CANNON -> "炮";
            case CChessPosition.PIECE_PAWN -> sd == 0 ? "兵" : "卒";
            default -> "?";
        };
    }
}
