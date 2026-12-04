package me.tuanzi.game.board.record;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 中国象棋与国际象棋 PGN 棋谱文本生成器。
 */
public final class PgnRecordWriter {
    public static final String CCHESS_INIT_FEN = "rnbakabnr/9/1c5c1/p1p1p1p1p/9/9/P1P1P1P1P/1C5C1/9/RNBAKABNR w - - 0 1";
    private static final DateTimeFormatter PGN_DATE_FMT = DateTimeFormatter.ofPattern("yyyy.MM.dd");
    private static final DateTimeFormatter PGN_TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int ROUNDS_PER_LINE = 6;
    private static final String CRLF = "\r\n";

    private PgnRecordWriter() {
    }

    /**
     * 格式化国际象棋标准 SAN PGN（含 Seven Tag Roster 与赌注/终止原因扩展标签）。
     */
    public static String formatWChess(BoardRecordMetadata meta, List<String> sanMoves) {
        StringBuilder sb = new StringBuilder();
        String pgnResult = meta.toPgnResult();

        appendTag(sb, "Event", "TuanziMod Chess Match");
        appendTag(sb, "Site", "Minecraft Server");
        appendTag(sb, "Date", PGN_DATE_FMT.format(meta.endTime()));
        appendTag(sb, "Round", "1");
        appendTag(sb, "White", meta.firstPlayerName());
        appendTag(sb, "Black", meta.secondPlayerName());
        appendTag(sb, "Result", pgnResult);
        appendTag(sb, "Time", PGN_TIME_FMT.format(meta.endTime()));
        appendTag(sb, "Termination", meta.toTerminationText());
        appendTag(sb, "Wager", meta.wagerLabel());
        sb.append('\n');

        appendMoveText(sb, sanMoves, pgnResult);
        return sb.toString();
    }

    /**
     * 格式化中国象棋中文纵线 PGN（包含 [Game "Chinese Chess"]、[Format "Chinese"]、标准 6 字段初始 [FEN] 与 CRLF 换行）。
     */
    public static String formatCChess(BoardRecordMetadata meta, List<String> chineseMoves) {
        StringBuilder sb = new StringBuilder();
        String pgnResult = meta.toPgnResult();

        appendTag(sb, "Game", "Chinese Chess", CRLF);
        appendTag(sb, "Event", "TuanziMod Xiangqi Match", CRLF);
        appendTag(sb, "Round", "1", CRLF);
        appendTag(sb, "Date", PGN_DATE_FMT.format(meta.endTime()), CRLF);
        appendTag(sb, "Site", "Minecraft Server", CRLF);
        appendTag(sb, "Red", meta.firstPlayerName(), CRLF);
        appendTag(sb, "Black", meta.secondPlayerName(), CRLF);
        appendTag(sb, "Result", pgnResult, CRLF);
        appendTag(sb, "Format", "Chinese", CRLF);
        appendTag(sb, "FEN", CCHESS_INIT_FEN, CRLF);
        appendTag(sb, "Time", PGN_TIME_FMT.format(meta.endTime()), CRLF);
        appendTag(sb, "Termination", meta.toTerminationText(), CRLF);
        appendTag(sb, "Wager", meta.wagerLabel(), CRLF);
        sb.append(CRLF);

        appendCChessMoveText(sb, chineseMoves, pgnResult);
        return sb.toString();
    }

    private static void appendTag(StringBuilder sb, String key, String value) {
        appendTag(sb, key, value, "\n");
    }

    private static void appendTag(StringBuilder sb, String key, String value, String lineEnding) {
        sb.append('[').append(key).append(" \"").append(escapeTagValue(value)).append("\"]").append(lineEnding);
    }

    private static void appendCChessMoveText(StringBuilder sb, List<String> moves, String pgnResult) {
        if (moves != null && !moves.isEmpty()) {
            for (int i = 0; i < moves.size(); i += 2) {
                int moveNo = (i / 2) + 1;
                sb.append(moveNo).append(". ").append(moves.get(i));
                if (i + 1 < moves.size()) {
                    sb.append(' ').append(moves.get(i + 1));
                }
                sb.append(CRLF);
            }
        }
        sb.append(pgnResult).append(CRLF);
    }

    private static void appendMoveText(StringBuilder sb, List<String> moves, String pgnResult) {
        if (moves != null && !moves.isEmpty()) {
            int roundLineCount = 0;
            for (int i = 0; i < moves.size(); i += 2) {
                int moveNo = (i / 2) + 1;
                if (roundLineCount > 0) {
                    sb.append(' ');
                }
                sb.append(moveNo).append(". ").append(moves.get(i));
                if (i + 1 < moves.size()) {
                    sb.append(' ').append(moves.get(i + 1));
                }
                roundLineCount++;
                if (roundLineCount >= ROUNDS_PER_LINE && i + 2 < moves.size()) {
                    sb.append('\n');
                    roundLineCount = 0;
                }
            }
            sb.append(' ');
        }
        sb.append(pgnResult).append('\n');
    }

    static String escapeTagValue(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace('\r', ' ')
                .replace('\n', ' ');
    }
}
