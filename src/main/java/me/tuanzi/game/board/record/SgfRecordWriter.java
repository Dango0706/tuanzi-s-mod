package me.tuanzi.game.board.record;

import org.jetbrains.annotations.Nullable;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 通用 SGF FF[4] 序列化器（同时服务于五子棋 GM[4] 与围棋 GM[1] 预留接口）。
 */
public final class SgfRecordWriter {
    private static final DateTimeFormatter SGF_DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter SGF_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int MOVES_PER_LINE = 10;

    private SgfRecordWriter() {
    }

    /**
     * SGF 单步走子（x/y < 0 表示围棋虚手 Pass，编码为 []）。
     */
    public record SgfMove(boolean isBlack, int x, int y) {
        public static SgfMove pass(boolean isBlack) {
            return new SgfMove(isBlack, -1, -1);
        }

        public boolean isPass() {
            return x < 0 || y < 0;
        }
    }

    /**
     * SGF 棋种与盘面附加配置项。
     */
    public record SgfOptions(
            int gameMode,
            int boardSize,
            @Nullable String komi,
            @Nullable String rules,
            @Nullable String customResult
    ) {
        public static SgfOptions gomoku() {
            return new SgfOptions(4, 15, null, null, null);
        }

        public static SgfOptions go(int boardSize, @Nullable String komi, @Nullable String rules,
                                    @Nullable String customResult) {
            return new SgfOptions(1, boardSize, komi, rules, customResult);
        }
    }

    /**
     * 生成完整 SGF 字符串。
     */
    public static String format(BoardRecordMetadata meta, SgfOptions options, List<SgfMove> moves) {
        StringBuilder sb = new StringBuilder();
        String result = (options.customResult() != null && !options.customResult().isBlank())
                ? options.customResult()
                : meta.toSgfResult();

        sb.append("(;FF[4]CA[UTF-8]")
                .append("GM[").append(options.gameMode()).append(']')
                .append("SZ[").append(options.boardSize()).append(']')
                .append("AP[TuanzisMod:").append(escapeValue(meta.modVersion())).append(']')
                .append("DT[").append(SGF_DATE_FMT.format(meta.endTime())).append(']')
                .append("PB[").append(escapeValue(meta.firstPlayerName())).append(']')
                .append("PW[").append(escapeValue(meta.secondPlayerName())).append(']');

        if (options.komi() != null && !options.komi().isBlank()) {
            sb.append("KM[").append(escapeValue(options.komi())).append(']');
        }
        if (options.rules() != null && !options.rules().isBlank()) {
            sb.append("RU[").append(escapeValue(options.rules())).append(']');
        }
        sb.append("RE[").append(escapeValue(result)).append(']');

        String comment = "Start: " + SGF_TIME_FMT.format(meta.startTime())
                + "\nEnd: " + SGF_TIME_FMT.format(meta.endTime())
                + "\nTermination: " + meta.toTerminationText()
                + "\nWager: " + meta.wagerLabel();
        sb.append("GC[").append(escapeValue(comment)).append("]\n");

        if (moves != null && !moves.isEmpty()) {
            int colCount = 0;
            for (SgfMove move : moves) {
                sb.append(';').append(move.isBlack() ? 'B' : 'W').append('[');
                if (!move.isPass()) {
                    if (move.x() >= options.boardSize() || move.y() >= options.boardSize()) {
                        throw new IllegalArgumentException(
                                "SGF move coordinate out of bounds: (" + move.x() + "," + move.y() + "), SZ=" + options.boardSize());
                    }
                    sb.append(coordChar(move.x())).append(coordChar(move.y()));
                }
                sb.append(']');
                colCount++;
                if (colCount >= MOVES_PER_LINE) {
                    sb.append('\n');
                    colCount = 0;
                }
            }
        }
        sb.append(")\n");
        return sb.toString();
    }

    private static char coordChar(int coord) {
        if (coord <= 25) {
            return (char) ('a' + coord);
        }
        return (char) ('A' + (coord - 26));
    }

    static String escapeValue(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("\\", "\\\\").replace("]", "\\]");
    }
}
