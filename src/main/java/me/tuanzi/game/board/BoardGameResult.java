package me.tuanzi.game.board;

/**
 * 棋盘对局结算结果枚举。
 */
public enum BoardGameResult {
    NONE,
    FIRST_WIN,
    SECOND_WIN,
    DRAW_FULL,
    DRAW_STALEMATE,
    DRAW_MOVE_LIMIT,
    DRAW_REPEAT,
    DRAW_AGREED,
    FIRST_RESIGN,
    SECOND_RESIGN,
    FIRST_TIMEOUT,
    SECOND_TIMEOUT;

    public static BoardGameResult fromOrdinal(int ordinal) {
        BoardGameResult[] values = values();
        if (ordinal < 0 || ordinal >= values.length) {
            return NONE;
        }
        return values[ordinal];
    }

    /**
     * 是否由先手方获胜（包括正常胜局、后手认输、后手离座超时）
     */
    public boolean isFirstWinner() {
        return this == FIRST_WIN || this == SECOND_RESIGN || this == SECOND_TIMEOUT;
    }

    /**
     * 是否由后手方获胜（包括正常胜局、先手认输、先手离座超时）
     */
    public boolean isSecondWinner() {
        return this == SECOND_WIN || this == FIRST_RESIGN || this == FIRST_TIMEOUT;
    }

    /**
     * 是否为和棋（退还双方赌注）
     */
    public boolean isDraw() {
        return this == DRAW_FULL
                || this == DRAW_STALEMATE
                || this == DRAW_MOVE_LIMIT
                || this == DRAW_REPEAT
                || this == DRAW_AGREED;
    }
}
