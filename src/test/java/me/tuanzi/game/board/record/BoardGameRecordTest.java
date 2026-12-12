package me.tuanzi.game.board.record;

import me.tuanzi.game.board.BoardGameResult;
import me.tuanzi.game.board.BoardGameType;
import me.tuanzi.game.board.cchess.CChessBoardHelper;
import me.tuanzi.game.board.cchess.CChessPosition;
import me.tuanzi.game.board.wchess.WChessBoardHelper;
import me.tuanzi.game.board.wchess.WChessPosition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 棋谱序列化器与记录管理器单元测试（中国象棋中文 PGN、国际象棋 SAN PGN、五子棋 SGF+RenLib .lib、围棋 SGF 预留、命名与防重名）。
 */
public class BoardGameRecordTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 11, 28, 16, 0, 0);
    private static final LocalDateTime END = LocalDateTime.of(2026, 11, 28, 16, 15, 30);

    @Test
    @DisplayName("中国象棋中文纵线记谱：开局、直线计格、斜线计列及同列多子消歧")
    void testCChessChineseNotation() {
        CChessPosition pos = new CChessPosition();
        pos.fromFen(CChessBoardHelper.INIT_FEN);

        // 红炮二平五：x=7+3=10, y=7+3=10 -> dst x=4+3=7, y=7+3=10
        int cannonMove = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 7, CChessPosition.RANK_TOP + 7),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 7)
        );
        assertEquals("炮二平五", CChessNotation.formatChinese(pos, cannonMove));
        assertTrue(pos.makeMove(cannonMove));

        // 黑马８进７（标准全角数字）：x=7+3=10, y=0+3=3 -> dst x=6+3=9, y=2+3=5
        int knightMove = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 7, CChessPosition.RANK_TOP),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 6, CChessPosition.RANK_TOP + 2)
        );
        assertEquals("马８进７", CChessNotation.formatChinese(pos, knightMove));
        assertTrue(pos.makeMove(knightMove));

        // 红车一进一（直线计格）：x=8+3=11, y=9+3=12 -> dst y=8+3=11
        int rookMove = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 8, CChessPosition.RANK_TOP + 9),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 8, CChessPosition.RANK_TOP + 8)
        );
        assertEquals("车一进一", CChessNotation.formatChinese(pos, rookMove));

        // 斜线进退计纵线：红相三进五
        int bishopMove = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 6, CChessPosition.RANK_TOP + 9),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 7)
        );
        assertEquals("相三进五", CChessNotation.formatChinese(pos, bishopMove));

        // 同列双车消歧：前车进二 / 后车平六
        CChessPosition doubleRook = new CChessPosition();
        doubleRook.fromFen("4k4/9/4R4/9/9/9/9/4R4/9/4K4 w");
        int frontRook = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 2),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 1)
        );
        int rearRook = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 7),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 3, CChessPosition.RANK_TOP + 7)
        );
        assertEquals("前车进一", CChessNotation.formatChinese(doubleRook, frontRook));
        assertEquals("后车平六", CChessNotation.formatChinese(doubleRook, rearRook));

        // 同列三兵消歧：前/中/后兵进一
        CChessPosition threePawns = new CChessPosition();
        threePawns.fromFen("4k4/9/4P4/9/4P4/9/4P4/9/9/4K4 w");
        int frontPawn = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 2),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 1)
        );
        int midPawn = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 4),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 3)
        );
        int rearPawn = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 6),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 5)
        );
        assertEquals("前兵进一", CChessNotation.formatChinese(threePawns, frontPawn));
        assertEquals("中兵进一", CChessNotation.formatChinese(threePawns, midPawn));
        assertEquals("后兵进一", CChessNotation.formatChinese(threePawns, rearPawn));

        // 同列双仕（士）与双相（象）不加前/后消歧（仅靠进退即可唯一区分）
        CChessPosition doubleRedAdvisor = new CChessPosition();
        doubleRedAdvisor.fromFen("4k4/9/9/9/9/9/9/9/3A5/3A1K3 w");
        int redAdvisorBack = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 3, CChessPosition.RANK_TOP + 8),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 9)
        );
        int redAdvisorFwd = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 3, CChessPosition.RANK_TOP + 9),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 8)
        );
        assertEquals("仕六退五", CChessNotation.formatChinese(doubleRedAdvisor, redAdvisorBack));
        assertEquals("仕六进五", CChessNotation.formatChinese(doubleRedAdvisor, redAdvisorFwd));

        CChessPosition doubleBlackAdvisor = new CChessPosition();
        doubleBlackAdvisor.fromFen("3a1k3/3a5/9/9/9/9/9/9/9/4K4 b");
        int blackAdvisorFwd = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 3, CChessPosition.RANK_TOP),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 1)
        );
        int blackAdvisorBack = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 3, CChessPosition.RANK_TOP + 1),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP)
        );
        assertEquals("士４进５", CChessNotation.formatChinese(doubleBlackAdvisor, blackAdvisorFwd));
        assertEquals("士４退５", CChessNotation.formatChinese(doubleBlackAdvisor, blackAdvisorBack));

        CChessPosition doubleRedBishop = new CChessPosition();
        doubleRedBishop.fromFen("4k4/9/9/9/9/2B6/9/9/9/2B2K3 w");
        int redBishopBack = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 2, CChessPosition.RANK_TOP + 5),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 7)
        );
        int redBishopFwd = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 2, CChessPosition.RANK_TOP + 9),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 7)
        );
        assertEquals("相七退五", CChessNotation.formatChinese(doubleRedBishop, redBishopBack));
        assertEquals("相七进五", CChessNotation.formatChinese(doubleRedBishop, redBishopFwd));

        CChessPosition doubleBlackBishop = new CChessPosition();
        doubleBlackBishop.fromFen("2b2k3/9/9/9/2b6/9/9/9/9/4K4 b");
        int blackBishopFwd = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 2, CChessPosition.RANK_TOP),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 2)
        );
        int blackBishopBack = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 2, CChessPosition.RANK_TOP + 4),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 4, CChessPosition.RANK_TOP + 2)
        );
        assertEquals("象３进５", CChessNotation.formatChinese(doubleBlackBishop, blackBishopFwd));
        assertEquals("象３退５", CChessNotation.formatChinese(doubleBlackBishop, blackBishopBack));

        // 黑方同列双卒消歧与直线步数（均输出全角数字）
        CChessPosition doubleBlackPawn = new CChessPosition();
        doubleBlackPawn.fromFen("4k4/9/9/3p5/9/3p5/9/9/9/4K4 b");
        int frontBlackPawn = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 3, CChessPosition.RANK_TOP + 5),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 2, CChessPosition.RANK_TOP + 5)
        );
        assertEquals("前卒平３", CChessNotation.formatChinese(doubleBlackPawn, frontBlackPawn));

        CChessPosition blackPawnAdvance = new CChessPosition();
        blackPawnAdvance.fromFen("4k4/9/9/6p2/9/9/9/9/9/4K4 b");
        int pawn7Advance1 = CChessPosition.MOVE(
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 6, CChessPosition.RANK_TOP + 3),
                CChessPosition.COORD_XY(CChessPosition.FILE_LEFT + 6, CChessPosition.RANK_TOP + 4)
        );
        assertEquals("卒７进１", CChessNotation.formatChinese(blackPawnAdvance, pawn7Advance1));

        // 完整 PGN 格式校验（含标准 6 字段 FEN、CRLF 换行、每回合独立成行与终局结果独立成行）
        BoardRecordMetadata meta = new BoardRecordMetadata(
                "Alice", "Bob", BoardGameResult.FIRST_WIN, START, END, true, "钻石 x3", "1.0.8-beta6");
        String pgn = PgnRecordWriter.formatCChess(meta, List.of("炮二平五", "马８进７", "马二进三"));
        assertTrue(pgn.contains("[Game \"Chinese Chess\"]\r\n"));
        assertTrue(pgn.contains("[Format \"Chinese\"]\r\n"));
        assertTrue(pgn.contains("[FEN \"rnbakabnr/9/1c5c1/p1p1p1p1p/9/9/P1P1P1P1P/1C5C1/9/RNBAKABNR w - - 0 1\"]\r\n"));
        assertTrue(pgn.contains("[Red \"Alice\"]\r\n"));
        assertTrue(pgn.contains("[Black \"Bob\"]\r\n"));
        assertTrue(pgn.contains("[Wager \"钻石 x3\"]\r\n"));
        assertTrue(pgn.endsWith("\r\n\r\n1. 炮二平五 马８进７\r\n2. 马二进三\r\n1-0\r\n"));
        assertFalse(pgn.replace("\r\n", "").contains("\n"));
    }

    @Test
    @DisplayName("中国象棋 PGN 落盘 GBK 编码、非 GBK 字符安全降级与国际象棋 UTF-8 隔离")
    void testCChessPgnGbkEncodingAndWChessUtf8(@TempDir Path tempDir) throws Exception {
        Charset gbk = BoardGameRecordManager.CCHESS_PGN_CHARSET;
        BoardRecordMetadata cchessMeta = new BoardRecordMetadata(
                "红方⚔", "黑方Player", BoardGameResult.FIRST_WIN, START, END, true, "钻石⚔ x3", "1.0.8-beta6");
        List<Path> cchessSaved = BoardGameRecordManager.saveRecord(
                tempDir, BoardGameType.CCHESS, cchessMeta, List.of("炮二平五", "马８进７"));
        assertEquals(1, cchessSaved.size());
        Path cchessFile = cchessSaved.get(0);
        assertTrue(Files.exists(cchessFile));

        byte[] rawBytes = Files.readAllBytes(cchessFile);
        byte[] expectedMoveBytes = "1. 炮二平五 马８进７\r\n1-0\r\n".getBytes(gbk);
        assertTrue(indexOfBytes(rawBytes, expectedMoveBytes) >= 0, "PGN 文件末尾着法应为标准 GBK 编码字节");

        String decodedGbk = new String(rawBytes, gbk);
        assertTrue(decodedGbk.contains("[Game \"Chinese Chess\"]"));
        assertTrue(decodedGbk.contains("[FEN \"" + PgnRecordWriter.CCHESS_INIT_FEN + "\"]"));
        assertTrue(decodedGbk.contains("[Red \"红方?\"]"));
        assertTrue(decodedGbk.contains("[Wager \"钻石? x3\"]"));

        // 验证国际象棋仍保持 UTF-8 编码与 LF 格式不受影响
        BoardRecordMetadata wchessMeta = new BoardRecordMetadata(
                "White", "Black", BoardGameResult.SECOND_WIN, START, END, true, "绿宝石 x2", "1.0.8-beta6");
        List<Path> wchessSaved = BoardGameRecordManager.saveRecord(
                tempDir, BoardGameType.WCHESS, wchessMeta, List.of("f3", "e5", "g4", "Qh4#"));
        assertEquals(1, wchessSaved.size());
        String wchessText = Files.readString(wchessSaved.get(0), StandardCharsets.UTF_8);
        assertTrue(wchessText.contains("[Wager \"绿宝石 x2\"]\n"));
        assertTrue(wchessText.contains("1. f3 e5 2. g4 Qh4# 0-1\n"));
    }

    private static int indexOfBytes(byte[] haystack, byte[] needle) {
        outer:
        for (int i = 0; i <= haystack.length - needle.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }

    @Test
    @DisplayName("国际象棋 SAN 记谱：吃子、王车易位、吃过路兵、底线升后、消歧与愚者将死")
    void testWChessSanNotation() {
        // 1. 愚者将死完整流程：1. f3 e5 2. g4 Qh4#
        WChessPosition pos = new WChessPosition();
        pos.fromFen(WChessBoardHelper.INIT_FEN);
        String[] moves = {"f2f3", "e7e5", "g2g4", "d8h4"};
        String[] expected = {"f3", "e5", "g4", "Qh4#"};
        for (int i = 0; i < moves.length; i++) {
            int mv = WChessPosition.MOVE(
                    WChessPosition.PARSE_COORD(moves[i], 0),
                    WChessPosition.PARSE_COORD(moves[i], 2)
            );
            WChessPosition before = new WChessPosition();
            before.fromFen(pos.toFen());
            assertTrue(pos.makeMove(mv));
            assertEquals(expected[i], WChessNotation.formatSan(before, mv, pos.inCheck(), pos.isMate()));
        }

        // 2. 王车易位（短易位 O-O 与长易位 O-O-O）
        WChessPosition castle = new WChessPosition();
        castle.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq -");
        int shortCastle = WChessPosition.MOVE(WChessPosition.PARSE_COORD("e1", 0), WChessPosition.PARSE_COORD("g1", 0));
        assertEquals("O-O", WChessNotation.formatSan(castle, shortCastle, false, false));
        assertTrue(castle.makeMove(shortCastle));
        int longCastle = WChessPosition.MOVE(WChessPosition.PARSE_COORD("e8", 0), WChessPosition.PARSE_COORD("c8", 0));
        assertEquals("O-O-O", WChessNotation.formatSan(castle, longCastle, false, false));

        // 3. 吃过路兵 + 底线升后
        WChessPosition ep = new WChessPosition();
        ep.fromFen("4k3/8/8/3pP3/8/8/8/4K3 w - d6");
        int epMove = WChessPosition.MOVE(WChessPosition.PARSE_COORD("e5", 0), WChessPosition.PARSE_COORD("d6", 0));
        assertEquals("exd6", WChessNotation.formatSan(ep, epMove, false, false));

        WChessPosition promo = new WChessPosition();
        promo.fromFen("7k/P7/8/8/8/8/8/7K w - -");
        int promoMove = WChessPosition.MOVE(WChessPosition.PARSE_COORD("a7", 0), WChessPosition.PARSE_COORD("a8", 0));
        assertEquals("a8=Q", WChessNotation.formatSan(promo, promoMove, false, false));

        // 4. 双车消歧（同行不同列 Rad1，同列不同行 R1e2）
        WChessPosition rookFile = new WChessPosition();
        rookFile.fromFen("4k3/8/8/8/8/8/8/R3R1K1 w - -");
        int rad1 = WChessPosition.MOVE(WChessPosition.PARSE_COORD("a1", 0), WChessPosition.PARSE_COORD("d1", 0));
        assertEquals("Rad1", WChessNotation.formatSan(rookFile, rad1, false, false));

        WChessPosition rookRank = new WChessPosition();
        rookRank.fromFen("4k3/8/8/8/R7/8/R7/4K3 w - -");
        int r2a3 = WChessPosition.MOVE(WChessPosition.PARSE_COORD("a2", 0), WChessPosition.PARSE_COORD("a3", 0));
        assertEquals("R2a3", WChessNotation.formatSan(rookRank, r2a3, false, false));
    }

    @Test
    @DisplayName("五子棋 SGF 与 RenLib 3.4 二进制 .lib 编解码校验（含非天元首步与 2 字节对齐注释）")
    void testGomokuSgfAndRenLibBinary() {
        BoardRecordMetadata meta = new BoardRecordMetadata(
                "BlackPlayer", "WhitePlayer", BoardGameResult.FIRST_WIN, START, END, false, "", "1.0.8-beta6");
        List<SgfRecordWriter.SgfMove> moves = List.of(
                new SgfRecordWriter.SgfMove(true, 7, 7),  // 天元 hh -> 0x78
                new SgfRecordWriter.SgfMove(false, 0, 0), // 角部 aa -> 0x01
                new SgfRecordWriter.SgfMove(true, 8, 7)   // ih -> 0x79
        );

        String sgf = SgfRecordWriter.format(meta, SgfRecordWriter.SgfOptions.gomoku(), moves);
        assertTrue(sgf.startsWith("(;FF[4]CA[UTF-8]GM[4]SZ[15]"));
        assertTrue(sgf.contains("PB[BlackPlayer]PW[WhitePlayer]RE[B+]"));
        assertTrue(sgf.contains(";B[hh];W[aa];B[ih]"));
        assertTrue(sgf.contains("Wager: 友谊切磋"));

        byte[] lib = RenLibWriter.encode(meta, moves);
        assertTrue(lib.length > 22);
        // 校验 20 字节魔数头与 3.4 版本号
        assertEquals((byte) 0xFF, lib[0]);
        assertEquals("RenLib", new String(lib, 1, 6, StandardCharsets.US_ASCII));
        assertEquals((byte) 0xFF, lib[7]);
        assertEquals(3, lib[8]);
        assertEquals(4, lib[9]);
        for (int i = 10; i < 20; i++) {
            assertEquals((byte) 0xFF, lib[i]);
        }

        // 校验根节点（pos=0x00, info=0x0A = NO_MOVE | COMMENT）与注释 2 字节偶对齐
        assertEquals(0x00, lib[20] & 0xFF);
        assertEquals(0x0A, lib[21] & 0xFF);

        int idx = 22;
        while (idx < lib.length && lib[idx] != 0x00) {
            idx++;
        }
        // 找到第一个 0x00 后，根据 2 字节对齐规则，节点起点必为偶数偏移
        idx++;
        if (((idx - 22) & 1) != 0) {
            assertEquals(0x00, lib[idx] & 0xFF);
            idx++;
        }

        // 校验剩余正好 3 个走子节点，每节点 2 字节
        assertEquals(moves.size() * 2, lib.length - idx);
        assertEquals(0x78, lib[idx] & 0xFF);     // (7,7) -> 7*16+8 = 0x78
        assertEquals(0x00, lib[idx + 1] & 0xFF); // 中间步 info = 0x00
        assertEquals(0x01, lib[idx + 2] & 0xFF); // (0,0) -> 0*16+1 = 0x01
        assertEquals(0x00, lib[idx + 3] & 0xFF);
        assertEquals(0x79, lib[idx + 4] & 0xFF); // (8,7) -> 7*16+9 = 0x79
        assertEquals(0x40, lib[idx + 5] & 0xFF); // 末步叶子 RIGHT = 0x40
    }

    @Test
    @DisplayName("围棋（Go）SGF 预留接口：支持 19 路、贴目、规则、虚手 Pass 与目录落盘")
    void testGoSgfReservation(@TempDir Path tempDir) throws Exception {
        BoardRecordMetadata meta = new BoardRecordMetadata(
                "GoBlack", "GoWhite", BoardGameResult.FIRST_WIN, START, END, false, "", "1.0.8-beta6");
        List<SgfRecordWriter.SgfMove> goMoves = List.of(
                new SgfRecordWriter.SgfMove(true, 15, 3),  // pd
                new SgfRecordWriter.SgfMove(false, 3, 15), // dp
                SgfRecordWriter.SgfMove.pass(true),
                SgfRecordWriter.SgfMove.pass(false)
        );
        var saved = GoRecordSupport.saveGoMatch(tempDir, meta, 19, "7.5", "Chinese", "B+2.5", goMoves);
        assertTrue(saved.isPresent());
        Path file = saved.get();
        assertTrue(Files.exists(file));
        assertTrue(file.getParent().endsWith(Path.of("棋谱", "围棋")));

        String content = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(content.contains("GM[1]SZ[19]"));
        assertTrue(content.contains("KM[7.5]RU[Chinese]RE[B+2.5]"));
        assertTrue(content.contains(";B[pd];W[dp];B[];W[]"));
    }

    @Test
    @DisplayName("记录管理器：文件名合法化、同秒防重名配对及 0 步空局跳过")
    void testRecordManagerNamingCollisionsAndEmptySkip(@TempDir Path tempDir) {
        assertEquals("a_b_c_", BoardGameRecordManager.sanitizeFileNamePart(" a/b:c* "));
        assertEquals("Player", BoardGameRecordManager.sanitizeFileNamePart("   ... "));

        BoardRecordMetadata meta = new BoardRecordMetadata(
                "P1:Bad", "P2/Name", BoardGameResult.SECOND_RESIGN, START, END, false, "", "1.0.8-beta6");

        // 0 步空局应跳过不产生文件
        List<Path> emptySkipped = BoardGameRecordManager.saveRecord(tempDir, BoardGameType.CCHESS, meta, List.of());
        assertTrue(emptySkipped.isEmpty());
        assertFalse(Files.exists(tempDir.resolve("棋谱")));

        // 五子棋连续保存 2 场同秒对局，验证 .sgf + .lib 同步获取 _1 后缀配对
        List<String> gomokuMoves = List.of("7,7", "7,8");
        List<Path> firstSave = BoardGameRecordManager.saveRecord(tempDir, BoardGameType.GOMOKU, meta, gomokuMoves);
        List<Path> secondSave = BoardGameRecordManager.saveRecord(tempDir, BoardGameType.GOMOKU, meta, gomokuMoves);

        assertEquals(2, firstSave.size());
        assertEquals(2, secondSave.size());
        assertEquals("P1_BadvsP2_Name-20261128-161530.sgf",
                firstSave.get(0).getFileName().toString());
        assertEquals("P1_BadvsP2_Name-20261128-161530.lib",
                firstSave.get(1).getFileName().toString());
        assertEquals("P1_BadvsP2_Name-20261128-161530_1.sgf",
                secondSave.get(0).getFileName().toString());
        assertEquals("P1_BadvsP2_Name-20261128-161530_1.lib",
                secondSave.get(1).getFileName().toString());
        assertTrue(Files.exists(secondSave.get(0)));
        assertTrue(Files.exists(secondSave.get(1)));
    }
}
