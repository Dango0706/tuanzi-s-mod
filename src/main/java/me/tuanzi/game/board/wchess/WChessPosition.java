/*
Position.java - Source Code for Mobile Chess, Part I (Rule Engine Only)

Mobile Chess - a Chess Program for Java ME
Designed by Morning Yellow, Version: 1.05, Last Modified: Mar. 2008
Copyright (C) 2008 mobilechess.sourceforge.net

This program is free software; you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation; either version 2 of the License, or
(at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.
*/
package me.tuanzi.game.board.wchess;

/**
 * 国际象棋纯规则引擎与局面表示（已移除开局库与 AI 评估搜索逻辑）。
 */
@SuppressWarnings("all")
public class WChessPosition {
    public static final int MAX_MOVE_NUM = 256;
    public static final int MAX_GEN_MOVES = 128;

    public static final int PIECE_KING = 0;
    public static final int PIECE_QUEEN = 1;
    public static final int PIECE_ROOK = 2;
    public static final int PIECE_BISHOP = 3;
    public static final int PIECE_KNIGHT = 4;
    public static final int PIECE_PAWN = 5;

    public static final int DIFF_LINE = 0;
    public static final int SAME_RANK = 1;
    public static final int SAME_FILE = 2;
    public static final int SAME_DIAG_A1H8 = 3;
    public static final int SAME_DIAG_A8H1 = 4;

    public static final int RANK_TOP = 0;
    public static final int RANK_BOTTOM = 7;
    public static final int FILE_LEFT = 4;
    public static final int FILE_RIGHT = 11;

    public static final byte[] LEGAL_SPAN = {
            0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 2, 0, 2, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 2, 1, 1, 1, 2, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 1, 0, 1, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 2, 1, 1, 1, 2, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 2, 0, 2, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0,
    };

    public static final byte[] SAME_LINE = {
            0, 0, 0, 0, 0, 0, 0, 0, 0,
            4, 0, 0, 0, 0, 0, 0, 2, 0, 0, 0, 0, 0, 0, 3, 0,
            0, 4, 0, 0, 0, 0, 0, 2, 0, 0, 0, 0, 0, 3, 0, 0,
            0, 0, 4, 0, 0, 0, 0, 2, 0, 0, 0, 0, 3, 0, 0, 0,
            0, 0, 0, 4, 0, 0, 0, 2, 0, 0, 0, 3, 0, 0, 0, 0,
            0, 0, 0, 0, 4, 0, 0, 2, 0, 0, 3, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 4, 0, 2, 0, 3, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 4, 2, 3, 0, 0, 0, 0, 0, 0, 0,
            1, 1, 1, 1, 1, 1, 1, 0, 1, 1, 1, 1, 1, 1, 1, 0,
            0, 0, 0, 0, 0, 0, 3, 2, 4, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 3, 0, 2, 0, 4, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 3, 0, 0, 2, 0, 0, 4, 0, 0, 0, 0, 0,
            0, 0, 0, 3, 0, 0, 0, 2, 0, 0, 0, 4, 0, 0, 0, 0,
            0, 0, 3, 0, 0, 0, 0, 2, 0, 0, 0, 0, 4, 0, 0, 0,
            0, 3, 0, 0, 0, 0, 0, 2, 0, 0, 0, 0, 0, 4, 0, 0,
            3, 0, 0, 0, 0, 0, 0, 2, 0, 0, 0, 0, 0, 0, 4, 0,
            0, 0, 0, 0, 0, 0, 0,
    };

    public static final byte[] PAWN_LINE = {
            0, 0, 0, 0, 3, 3, 3, 3, 3, 3, 3, 3, 0, 0, 0, 0,
            0, 0, 0, 0, 2, 2, 2, 2, 2, 2, 2, 2, 0, 0, 0, 0,
            0, 0, 0, 0, 5, 5, 5, 5, 5, 5, 5, 5, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 6, 6, 6, 6, 6, 6, 6, 6, 0, 0, 0, 0,
            0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0,
            0, 0, 0, 0, 4, 4, 4, 4, 4, 4, 4, 4, 0, 0, 0, 0,
    };

    public static final int[] KING_DELTA = {-17, -16, -15, -1, 1, 15, 16, 17};
    public static final int[] ROOK_DELTA = {-16, -1, 1, 16};
    public static final int[] BISHOP_DELTA = {-17, -15, 15, 17};
    public static final int[] KNIGHT_DELTA = {-33, -31, -18, -14, 14, 18, 31, 33};
    public static final int[] CASTLING_DIRECTION = {1, -1, 1, -1};
    public static final int[] CASTLING_KING_SRC = {0x78, 0x78, 0x08, 0x08};
    public static final int[] CASTLING_ROOK_DST = {0x79, 0x77, 0x09, 0x07};
    public static final int[] CASTLING_KING_DST = {0x7a, 0x76, 0x0a, 0x06};
    public static final int[] CASTLING_ROOK_SRC = {0x7b, 0x74, 0x0b, 0x04};

    public static boolean IN_BOARD(int sq) {
        return ((sq - 4) & 0x88) == 0;
    }

    public static int RANK_Y(int sq) {
        return sq >> 4;
    }

    public static int FILE_X(int sq) {
        return sq & 15;
    }

    public static int COORD_XY(int x, int y) {
        return x + (y << 4);
    }

    public static int SQUARE_FORWARD(int sq, int sd) {
        return sq - 16 + (sd << 5);
    }

    public static int FORWARD_DELTA(int sd) {
        return (sd << 5) - 16;
    }

    public static boolean PAWN_INIT(int sq, int sd) {
        return PAWN_LINE[sq] == sd + 1;
    }

    public static boolean PAWN_PROMOTION(int sq, int sd) {
        return PAWN_LINE[sq] == sd + 3;
    }

    public static boolean PAWN_EN_PASSANT(int sq, int sd) {
        return PAWN_LINE[sq] == sd + 5;
    }

    public static boolean KING_SPAN(int sqSrc, int sqDst) {
        return LEGAL_SPAN[sqDst - sqSrc + 128] == 1;
    }

    public static boolean KNIGHT_SPAN(int sqSrc, int sqDst) {
        return LEGAL_SPAN[sqDst - sqSrc + 128] == 2;
    }

    public static int SAME_LINE(int sqSrc, int sqDst) {
        return SAME_LINE[sqDst - sqSrc + 128];
    }

    public static int CASTLING_TYPE(int sd, int sqSrc, int sqDst) {
        return (sd << 1) + (sqDst > sqSrc ? 0 : 1);
    }

    public static int SIDE_TAG(int sd) {
        return 8 + (sd << 3);
    }

    public static int OPP_SIDE_TAG(int sd) {
        return 16 - (sd << 3);
    }

    public static int SRC(int mv) {
        return mv & 127;
    }

    public static int DST(int mv) {
        return mv >> 7;
    }

    public static int MOVE(int sqSrc, int sqDst) {
        return sqSrc + (sqDst << 7);
    }

    public static int PIECE_TYPE(int pc) {
        return pc & 7;
    }

    public static int PARSE_COORD(String str, int index) {
        int sq = 0;
        if (index < 0 || index >= str.length()) {
            return 0;
        }
        int c = str.charAt(index);
        if (c >= 'a' && c <= 'h') {
            if (index + 1 >= str.length()) {
                return 0;
            }
            char c2 = str.charAt(index + 1);
            if (c2 >= '1' && c2 <= '8') {
                sq = COORD_XY(c - 'a' + FILE_LEFT, '8' - c2 + RANK_TOP);
            }
        }
        return sq;
    }

    public static String SQUARE_STR(int sq) {
        return "" + (char) ('a' + FILE_X(sq) - FILE_LEFT) + (char) ('8' - RANK_Y(sq) + RANK_TOP);
    }

    public static final int PreGen_zobristKeyPlayer;
    public static final int[][] PreGen_zobristKeyTable = new int[12][128];

    static {
        WChessUtilCore.RC4 rc4 = new WChessUtilCore.RC4(new byte[]{0});
        PreGen_zobristKeyPlayer = rc4.nextLong();
        rc4.nextLong();
        rc4.nextLong();
        for (int i = 0; i < 12; i++) {
            for (int j = 0; j < 128; j++) {
                PreGen_zobristKeyTable[i][j] = rc4.nextLong();
                rc4.nextLong();
                rc4.nextLong();
            }
        }
    }

    public int sdPlayer;
    public byte[] squares = new byte[128];

    public int zobristKey;
    public int moveNum;

    public int[] mvList = new int[MAX_MOVE_NUM];
    public int[] pcList = new int[MAX_MOVE_NUM];
    public int[] keyList = new int[MAX_MOVE_NUM];
    public boolean[] chkList = new boolean[MAX_MOVE_NUM];
    public boolean[] specialMoveList = new boolean[MAX_MOVE_NUM];
    public int[] castlingBitsList = new int[MAX_MOVE_NUM];
    public int[] sqEnPassantList = new int[MAX_MOVE_NUM];

    public void clearBoard() {
        sdPlayer = 0;
        for (int sq = 0; sq < 128; sq++) {
            squares[sq] = 0;
        }
        zobristKey = 0;
    }

    public boolean captured() {
        return pcList[moveNum - 1] > 0;
    }

    public boolean inCheck() {
        return chkList[moveNum - 1];
    }

    public int castlingBits() {
        return castlingBitsList[moveNum - 1];
    }

    public int enPassantSquare() {
        return sqEnPassantList[moveNum - 1];
    }

    public boolean canCastling(int castling) {
        if (!inCheck() && (castlingBits() & (1 << castling)) != 0) {
            int delta = CASTLING_DIRECTION[castling];
            int sqSrc = CASTLING_KING_SRC[castling] + delta;
            int sqDst = CASTLING_ROOK_SRC[castling];
            while (sqSrc != sqDst) {
                if (squares[sqSrc] > 0) {
                    return false;
                }
                sqSrc += delta;
            }
            return !checked(CASTLING_ROOK_DST[castling]);
        }
        return false;
    }

    public void setIrrev() {
        setIrrev(castlingBits(), enPassantSquare());
    }

    public void setIrrev(int castlingBits, int sqEnPassant) {
        mvList[0] = pcList[0] = 0;
        castlingBitsList[0] = castlingBits;
        sqEnPassantList[0] = sqEnPassant;
        chkList[0] = checked();
        moveNum = 1;
    }

    public void addPiece(int sq, int pc, boolean del) {
        int pcAdjust;
        squares[sq] = (byte) (del ? 0 : pc);
        if (pc < 16) {
            pcAdjust = pc - 8;
        } else {
            pcAdjust = pc - 16 + 6;
        }
        zobristKey ^= PreGen_zobristKeyTable[pcAdjust][sq];
    }

    public void addPiece(int sq, int pc) {
        addPiece(sq, pc, false);
    }

    public void delPiece(int sq, int pc) {
        addPiece(sq, pc, true);
    }

    public void movePiece() {
        int sqSrc = SRC(mvList[moveNum]);
        int sqDst = DST(mvList[moveNum]);
        int pcCaptured = squares[sqDst];
        if (pcCaptured > 0) {
            delPiece(sqDst, pcCaptured);
        }
        int pc = squares[sqSrc];
        delPiece(sqSrc, pc);
        addPiece(sqDst, pc);
        pcList[moveNum] = pcCaptured;
        specialMoveList[moveNum] = false;
        castlingBitsList[moveNum] = castlingBits();
        sqEnPassantList[moveNum] = 0;
        if (PIECE_TYPE(pcCaptured) == PIECE_ROOK) {
            int castling = (1 - sdPlayer) << 1;
            if (sqDst == CASTLING_ROOK_SRC[castling]) {
                castlingBitsList[moveNum] &= ~(1 << castling);
            } else if (sqDst == CASTLING_ROOK_SRC[castling + 1]) {
                castlingBitsList[moveNum] &= ~(1 << (castling + 1));
            }
        }
        if (PIECE_TYPE(pc) == PIECE_KING) {
            if (!KING_SPAN(sqSrc, sqDst)) {
                int castling = CASTLING_TYPE(sdPlayer, sqSrc, sqDst);
                delPiece(CASTLING_ROOK_SRC[castling], pc - PIECE_KING + PIECE_ROOK);
                addPiece(CASTLING_ROOK_DST[castling], pc - PIECE_KING + PIECE_ROOK);
                specialMoveList[moveNum] = true;
            }
            castlingBitsList[moveNum] &= ~(3 << (sdPlayer << 1));
        } else if (PIECE_TYPE(pc) == PIECE_PAWN) {
            if (PAWN_PROMOTION(sqDst, sdPlayer)) {
                delPiece(sqDst, pc);
                addPiece(sqDst, pc - PIECE_PAWN + PIECE_QUEEN);
                specialMoveList[moveNum] = true;
            } else if (sqDst == enPassantSquare()) {
                int sqCaptured = sqDst - FORWARD_DELTA(sdPlayer);
                pcCaptured = squares[sqCaptured];
                delPiece(sqCaptured, pcCaptured);
                pcList[moveNum] = pcCaptured;
                specialMoveList[moveNum] = true;
            } else {
                int delta = FORWARD_DELTA(sdPlayer);
                if (sqDst == sqSrc + (delta << 1)) {
                    sqEnPassantList[moveNum] = sqSrc + delta;
                }
            }
        } else if (PIECE_TYPE(pc) == PIECE_ROOK) {
            int castling = sdPlayer << 1;
            if (sqSrc == CASTLING_ROOK_SRC[castling]) {
                castlingBitsList[moveNum] &= ~(1 << castling);
            } else if (sqSrc == CASTLING_ROOK_SRC[castling + 1]) {
                castlingBitsList[moveNum] &= ~(1 << (castling + 1));
            }
        }
    }

    public void undoMovePiece() {
        int sqSrc = SRC(mvList[moveNum]);
        int sqDst = DST(mvList[moveNum]);
        int pc = squares[sqDst];
        delPiece(sqDst, pc);
        addPiece(sqSrc, pc);
        if (pcList[moveNum] > 0) {
            addPiece(sqDst, pcList[moveNum]);
        }
        if (specialMoveList[moveNum]) {
            if (PIECE_TYPE(pc) == PIECE_KING) {
                int castling = CASTLING_TYPE(sdPlayer, sqSrc, sqDst);
                delPiece(CASTLING_ROOK_DST[castling], pc - PIECE_KING + PIECE_ROOK);
                addPiece(CASTLING_ROOK_SRC[castling], pc - PIECE_KING + PIECE_ROOK);
            } else if (PAWN_PROMOTION(sqDst, sdPlayer)) {
                delPiece(sqSrc, pc);
                addPiece(sqSrc, pc - PIECE_QUEEN + PIECE_PAWN);
            } else {
                delPiece(sqDst, pcList[moveNum]);
                addPiece(sqDst - FORWARD_DELTA(sdPlayer), pcList[moveNum]);
            }
        }
    }

    public void changeSide() {
        sdPlayer = 1 - sdPlayer;
        zobristKey ^= PreGen_zobristKeyPlayer;
    }

    public boolean makeMove(int mv) {
        if (moveNum >= MAX_MOVE_NUM - 1) {
            setIrrev();
        }
        keyList[moveNum] = zobristKey;
        mvList[moveNum] = mv;
        movePiece();
        if (checked()) {
            undoMovePiece();
            return false;
        }
        changeSide();
        chkList[moveNum] = checked();
        moveNum++;
        return true;
    }

    public void undoMakeMove() {
        moveNum--;
        changeSide();
        undoMovePiece();
    }

    public int fenPiece(char c) {
        return switch (c) {
            case 'K' -> PIECE_KING;
            case 'Q' -> PIECE_QUEEN;
            case 'R' -> PIECE_ROOK;
            case 'B' -> PIECE_BISHOP;
            case 'N' -> PIECE_KNIGHT;
            case 'P' -> PIECE_PAWN;
            default -> -1;
        };
    }

    public void fromFen(String fen) {
        if (fen == null || fen.isBlank()) {
            fen = WChessBoardHelper.INIT_FEN;
        }
        clearBoard();
        int y = RANK_TOP;
        int x = FILE_LEFT;
        int index = 0;
        if (index == fen.length()) {
            setIrrev(0, 0);
            return;
        }
        char c = fen.charAt(index);
        while (c != ' ') {
            if (c == '/') {
                x = FILE_LEFT;
                y++;
                if (y > RANK_BOTTOM) {
                    break;
                }
            } else if (c >= '1' && c <= '8') {
                x += (c - '0');
            } else if (c >= 'A' && c <= 'Z') {
                if (x <= FILE_RIGHT) {
                    if (c != 'P' || (y != RANK_TOP && y != RANK_BOTTOM)) {
                        int pt = fenPiece(c);
                        if (pt >= 0) {
                            addPiece(COORD_XY(x, y), pt + 8);
                        }
                    }
                    x++;
                }
            } else if (c >= 'a' && c <= 'z') {
                if (x <= FILE_RIGHT) {
                    if (c != 'p' || (y != RANK_TOP && y != RANK_BOTTOM)) {
                        int pt = fenPiece((char) (c + 'A' - 'a'));
                        if (pt >= 0) {
                            addPiece(COORD_XY(x, y), pt + 16);
                        }
                    }
                    x++;
                }
            }
            index++;
            if (index == fen.length()) {
                setIrrev(0, 0);
                return;
            }
            c = fen.charAt(index);
        }
        index++;
        if (index >= fen.length()) {
            setIrrev(0, 0);
            return;
        }
        if (sdPlayer == (fen.charAt(index) == 'b' ? 0 : 1)) {
            changeSide();
        }
        index++;
        if (index >= fen.length()) {
            setIrrev(0, 0);
            return;
        }
        int castlingBits = 0;
        index++;
        if (index >= fen.length()) {
            setIrrev(0, 0);
            return;
        }
        c = fen.charAt(index);
        while (c != ' ') {
            switch (c) {
                case 'K':
                    if (squares[0x78] == 8 && squares[0x7b] == 10) {
                        castlingBits += 1;
                    }
                    break;
                case 'Q':
                    if (squares[0x78] == 8 && squares[0x74] == 10) {
                        castlingBits += 2;
                    }
                    break;
                case 'k':
                    if (squares[0x08] == 16 && squares[0x0b] == 18) {
                        castlingBits += 4;
                    }
                    break;
                case 'q':
                    if (squares[0x08] == 16 && squares[0x04] == 18) {
                        castlingBits += 8;
                    }
                    break;
            }
            index++;
            if (index == fen.length()) {
                setIrrev(castlingBits, 0);
                return;
            }
            c = fen.charAt(index);
        }
        int sqEnPassant = PARSE_COORD(fen, index + 1);
        if (sqEnPassant > 0 && PAWN_EN_PASSANT(sqEnPassant, sdPlayer) &&
                squares[sqEnPassant - FORWARD_DELTA(sdPlayer)] > 0) {
            setIrrev(castlingBits, sqEnPassant);
        } else {
            setIrrev(castlingBits, 0);
        }
    }

    public static final String FEN_PIECE = "        KQRBNP  kqrbnp  ";
    public static final String CASTLING_CHAR = "KQkq";

    public String toFen() {
        StringBuilder fen = new StringBuilder();
        for (int y = RANK_TOP; y <= RANK_BOTTOM; y++) {
            int k = 0;
            for (int x = FILE_LEFT; x <= FILE_RIGHT; x++) {
                int pc = squares[COORD_XY(x, y)];
                if (pc > 0) {
                    if (k > 0) {
                        fen.append((char) ('0' + k));
                        k = 0;
                    }
                    fen.append(FEN_PIECE.charAt(pc));
                } else {
                    k++;
                }
            }
            if (k > 0) {
                fen.append((char) ('0' + k));
            }
            fen.append('/');
        }
        fen.setCharAt(fen.length() - 1, ' ');
        fen.append(sdPlayer == 0 ? 'w' : 'b');
        fen.append(' ');
        int castlingBits = castlingBits();
        if (castlingBits == 0) {
            fen.append('-');
        } else {
            for (int castling = 0; castling < 4; castling++) {
                if ((castlingBits & (1 << castling)) != 0) {
                    fen.append(CASTLING_CHAR.charAt(castling));
                }
            }
        }
        fen.append(' ');
        fen.append(enPassantSquare() > 0 ? SQUARE_STR(enPassantSquare()) : "-");
        return fen.toString();
    }

    public int generateAllMoves(int[] mvs) {
        int moves = 0;
        int pcSelfSide = SIDE_TAG(sdPlayer);
        int pcOppSide = OPP_SIDE_TAG(sdPlayer);
        for (int i = 0; i < 2; i++) {
            int castling = (sdPlayer << 1) + i;
            if (canCastling(castling)) {
                mvs[moves++] = MOVE(CASTLING_KING_SRC[castling], CASTLING_KING_DST[castling]);
            }
        }
        for (int sqSrc = 0; sqSrc < 128; sqSrc++) {
            int pcSrc = squares[sqSrc];
            if ((pcSrc & pcSelfSide) == 0) {
                continue;
            }
            switch (pcSrc - pcSelfSide) {
                case PIECE_KING:
                    for (int i = 0; i < 8; i++) {
                        int sqDst = sqSrc + KING_DELTA[i];
                        if (IN_BOARD(sqDst) && (squares[sqDst] & pcSelfSide) == 0) {
                            mvs[moves++] = MOVE(sqSrc, sqDst);
                        }
                    }
                    break;
                case PIECE_QUEEN:
                    for (int i = 0; i < 8; i++) {
                        int delta = KING_DELTA[i];
                        int sqDst = sqSrc + delta;
                        while (IN_BOARD(sqDst)) {
                            int pcDst = squares[sqDst];
                            if (pcDst == 0) {
                                mvs[moves++] = MOVE(sqSrc, sqDst);
                            } else {
                                if ((pcDst & pcOppSide) != 0) {
                                    mvs[moves++] = MOVE(sqSrc, sqDst);
                                }
                                break;
                            }
                            sqDst += delta;
                        }
                    }
                    break;
                case PIECE_ROOK:
                    for (int i = 0; i < 4; i++) {
                        int delta = ROOK_DELTA[i];
                        int sqDst = sqSrc + delta;
                        while (IN_BOARD(sqDst)) {
                            int pcDst = squares[sqDst];
                            if (pcDst == 0) {
                                mvs[moves++] = MOVE(sqSrc, sqDst);
                            } else {
                                if ((pcDst & pcOppSide) != 0) {
                                    mvs[moves++] = MOVE(sqSrc, sqDst);
                                }
                                break;
                            }
                            sqDst += delta;
                        }
                    }
                    break;
                case PIECE_BISHOP:
                    for (int i = 0; i < 4; i++) {
                        int delta = BISHOP_DELTA[i];
                        int sqDst = sqSrc + delta;
                        while (IN_BOARD(sqDst)) {
                            int pcDst = squares[sqDst];
                            if (pcDst == 0) {
                                mvs[moves++] = MOVE(sqSrc, sqDst);
                            } else {
                                if ((pcDst & pcOppSide) != 0) {
                                    mvs[moves++] = MOVE(sqSrc, sqDst);
                                }
                                break;
                            }
                            sqDst += delta;
                        }
                    }
                    break;
                case PIECE_KNIGHT:
                    for (int i = 0; i < 8; i++) {
                        int sqDst = sqSrc + KNIGHT_DELTA[i];
                        if (IN_BOARD(sqDst) && (squares[sqDst] & pcSelfSide) == 0) {
                            mvs[moves++] = MOVE(sqSrc, sqDst);
                        }
                    }
                    break;
                case PIECE_PAWN:
                    int delta = FORWARD_DELTA(sdPlayer);
                    int sqDst = sqSrc + delta;
                    if (IN_BOARD(sqDst) && squares[sqDst] == 0) {
                        mvs[moves++] = MOVE(sqSrc, sqDst);
                        if (PAWN_INIT(sqSrc, sdPlayer)) {
                            sqDst += delta;
                            if (squares[sqDst] == 0) {
                                mvs[moves++] = MOVE(sqSrc, sqDst);
                            }
                        }
                    }
                    int sqTmp = sqSrc + delta;
                    for (int i = -1; i <= 1; i += 2) {
                        sqDst = sqTmp + i;
                        if (!IN_BOARD(sqDst)) {
                            continue;
                        }
                        int pcDst = squares[sqDst];
                        if (sqDst == enPassantSquare()) {
                            pcDst = squares[sqDst - delta];
                        }
                        if ((pcDst & pcOppSide) != 0) {
                            mvs[moves++] = MOVE(sqSrc, sqDst);
                        }
                    }
                    break;
            }
        }
        return moves;
    }

    public boolean legalMove(int mv) {
        int sqSrc = SRC(mv);
        int sqDst = DST(mv);
        if (!IN_BOARD(sqSrc) || !IN_BOARD(sqDst)) {
            return false;
        }
        int pcSrc = squares[sqSrc];
        int pcSelfSide = SIDE_TAG(sdPlayer);
        if ((pcSrc & pcSelfSide) == 0) {
            return false;
        }
        int pcDst = squares[sqDst];
        if ((pcDst & pcSelfSide) != 0) {
            return false;
        }
        int pieceType = pcSrc - pcSelfSide;
        switch (pieceType) {
            case PIECE_KING:
                if (KING_SPAN(sqSrc, sqDst)) {
                    return true;
                }
                int castling = CASTLING_TYPE(sdPlayer, sqSrc, sqDst);
                return (CASTLING_KING_DST[castling] == sqDst && canCastling(castling));
            case PIECE_KNIGHT:
                return KNIGHT_SPAN(sqSrc, sqDst);
            case PIECE_QUEEN:
            case PIECE_ROOK:
            case PIECE_BISHOP:
                int delta;
                switch (SAME_LINE(sqSrc, sqDst)) {
                    case DIFF_LINE:
                        return false;
                    case SAME_RANK:
                        if (pieceType == PIECE_BISHOP) {
                            return false;
                        }
                        delta = (sqDst < sqSrc ? -1 : 1);
                        break;
                    case SAME_FILE:
                        if (pieceType == PIECE_BISHOP) {
                            return false;
                        }
                        delta = (sqDst < sqSrc ? -16 : 16);
                        break;
                    case SAME_DIAG_A1H8:
                        if (pieceType == PIECE_ROOK) {
                            return false;
                        }
                        delta = (sqDst < sqSrc ? -15 : 15);
                        break;
                    case SAME_DIAG_A8H1:
                        if (pieceType == PIECE_ROOK) {
                            return false;
                        }
                        delta = (sqDst < sqSrc ? -17 : 17);
                        break;
                    default:
                        return false;
                }
                int sqTmp = sqSrc + delta;
                while (sqTmp != sqDst) {
                    if (squares[sqTmp] > 0) {
                        return false;
                    }
                    sqTmp += delta;
                }
                return true;
            case PIECE_PAWN:
                delta = FORWARD_DELTA(sdPlayer);
                sqTmp = sqSrc + delta;
                if (pcDst != 0 || sqDst == enPassantSquare()) {
                    return (sqDst == sqTmp - 1 || sqDst == sqTmp + 1);
                }
                return (sqDst == sqTmp || (sqDst == sqTmp + delta &&
                        PAWN_INIT(sqSrc, sdPlayer) && squares[sqTmp] == 0));
            default:
                return false;
        }
    }

    public boolean checked() {
        int pcSelfSide = SIDE_TAG(sdPlayer);
        for (int sqSrc = 0; sqSrc < 128; sqSrc++) {
            if (squares[sqSrc] == pcSelfSide + PIECE_KING) {
                return checked(sqSrc);
            }
        }
        return false;
    }

    public boolean checked(int sqSrc) {
        int pcOppSide = OPP_SIDE_TAG(sdPlayer);
        int sqTmp = sqSrc + FORWARD_DELTA(sdPlayer);
        for (int i = -1; i <= 1; i += 2) {
            int sqDst = sqTmp + i;
            if (IN_BOARD(sqDst) && squares[sqDst] == pcOppSide + PIECE_PAWN) {
                return true;
            }
        }
        for (int i = 0; i < 8; i++) {
            int sqDst = sqSrc + KING_DELTA[i];
            if (IN_BOARD(sqDst) && squares[sqDst] == pcOppSide + PIECE_KING) {
                return true;
            }
        }
        for (int i = 0; i < 8; i++) {
            int sqDst = sqSrc + KNIGHT_DELTA[i];
            if (IN_BOARD(sqDst) && squares[sqDst] == pcOppSide + PIECE_KNIGHT) {
                return true;
            }
        }
        for (int i = 0; i < 4; i++) {
            int delta = BISHOP_DELTA[i];
            int sqDst = sqSrc + delta;
            while (IN_BOARD(sqDst)) {
                int pcDst = squares[sqDst];
                if (pcDst > 0) {
                    if (pcDst == pcOppSide + PIECE_BISHOP || pcDst == pcOppSide + PIECE_QUEEN) {
                        return true;
                    }
                    break;
                }
                sqDst += delta;
            }
        }
        for (int i = 0; i < 4; i++) {
            int delta = ROOK_DELTA[i];
            int sqDst = sqSrc + delta;
            while (IN_BOARD(sqDst)) {
                int pcDst = squares[sqDst];
                if (pcDst > 0) {
                    if (pcDst == pcOppSide + PIECE_ROOK || pcDst == pcOppSide + PIECE_QUEEN) {
                        return true;
                    }
                    break;
                }
                sqDst += delta;
            }
        }
        return false;
    }

    public boolean isMate() {
        int[] mvs = new int[MAX_GEN_MOVES];
        int moves = generateAllMoves(mvs);
        for (int i = 0; i < moves; i++) {
            if (makeMove(mvs[i])) {
                undoMakeMove();
                return false;
            }
        }
        return true;
    }

    public boolean isRep() {
        return isRep(1);
    }

    public boolean isRep(int recur_) {
        int recur = recur_;
        boolean selfSide = false;
        int index = moveNum - 1;
        while (mvList[index] > 0 && pcList[index] == 0) {
            if (selfSide) {
                if (keyList[index] == zobristKey) {
                    recur--;
                    if (recur == 0) {
                        return true;
                    }
                }
            }
            selfSide = !selfSide;
            index--;
        }
        return false;
    }
}
