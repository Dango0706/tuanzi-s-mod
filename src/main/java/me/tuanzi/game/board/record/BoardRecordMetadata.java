package me.tuanzi.game.board.record;

import me.tuanzi.game.board.BoardGameResult;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDateTime;

/**
 * 棋谱导出共用对局元数据（包含双方名称、起止时间、胜负结果、结束原因与赌注描述）。
 */
public record BoardRecordMetadata(
        String firstPlayerName,
        String secondPlayerName,
        BoardGameResult result,
        @Nullable LocalDateTime startTime,
        LocalDateTime endTime,
        boolean wagerEnabled,
        String wagerDescription,
        String modVersion
) {
    public static final String DEFAULT_MOD_VERSION = "1.0.8-beta6";

    public BoardRecordMetadata {
        firstPlayerName = normalizeName(firstPlayerName, "Player1");
        secondPlayerName = normalizeName(secondPlayerName, "Player2");
        result = result != null ? result : BoardGameResult.NONE;
        endTime = endTime != null ? endTime : LocalDateTime.now();
        startTime = startTime != null ? startTime : endTime;
        wagerDescription = wagerDescription != null ? wagerDescription.trim() : "";
        modVersion = (modVersion != null && !modVersion.isBlank()) ? modVersion : DEFAULT_MOD_VERSION;
    }

    private static String normalizeName(@Nullable String name, String fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        return name.trim();
    }

    /**
     * PGN 标准结果字段（先手胜 1-0，后手胜 0-1，和棋 1/2-1/2）
     */
    public String toPgnResult() {
        if (result.isFirstWinner()) {
            return "1-0";
        }
        if (result.isSecondWinner()) {
            return "0-1";
        }
        if (result.isDraw()) {
            return "1/2-1/2";
        }
        return "*";
    }

    /**
     * SGF 标准 RE 属性值（如 B+、B+R、B+T、W+R、Draw 等）
     */
    public String toSgfResult() {
        return switch (result) {
            case FIRST_WIN -> "B+";
            case SECOND_WIN -> "W+";
            case SECOND_RESIGN -> "B+R";
            case FIRST_RESIGN -> "W+R";
            case SECOND_TIMEOUT -> "B+T";
            case FIRST_TIMEOUT -> "W+T";
            case DRAW_FULL, DRAW_STALEMATE, DRAW_MOVE_LIMIT, DRAW_REPEAT, DRAW_AGREED -> "Draw";
            case NONE -> "?";
        };
    }

    /**
     * 结束原因英文标准描述（兼容 PGN Termination 标签与棋谱注释）
     */
    public String toTerminationText() {
        return switch (result) {
            case FIRST_WIN, SECOND_WIN -> "Normal";
            case FIRST_RESIGN, SECOND_RESIGN -> "Resignation";
            case FIRST_TIMEOUT, SECOND_TIMEOUT -> "Time forfeit";
            case DRAW_AGREED -> "Draw by agreement";
            case DRAW_STALEMATE -> "Stalemate";
            case DRAW_MOVE_LIMIT -> "Move limit draw";
            case DRAW_REPEAT -> "Threefold repetition";
            case DRAW_FULL -> "Board full draw";
            case NONE -> "Unterminated";
        };
    }

    /**
     * 赌注可读描述（友谊切磋或“物品 x数量”）
     */
    public String wagerLabel() {
        if (wagerEnabled && !wagerDescription.isBlank()) {
            return wagerDescription;
        }
        return "友谊切磋";
    }
}
