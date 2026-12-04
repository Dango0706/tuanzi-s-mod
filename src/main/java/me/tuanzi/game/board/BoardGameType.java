package me.tuanzi.game.board;

/**
 * 棋盘游戏类型枚举：五子棋、中国象棋、国际象棋。
 */
public enum BoardGameType {
    GOMOKU(
            "gomoku",
            "gui.tuanzis_mod.board_game.side.black",
            "gui.tuanzis_mod.board_game.side.white"
    ),
    CCHESS(
            "cchess",
            "gui.tuanzis_mod.board_game.side.red",
            "gui.tuanzis_mod.board_game.side.black"
    ),
    WCHESS(
            "wchess",
            "gui.tuanzis_mod.board_game.side.white",
            "gui.tuanzis_mod.board_game.side.black"
    );

    private final String id;
    private final String firstSideKey;
    private final String secondSideKey;

    BoardGameType(String id, String firstSideKey, String secondSideKey) {
        this.id = id;
        this.firstSideKey = firstSideKey;
        this.secondSideKey = secondSideKey;
    }

    public String getId() {
        return id;
    }

    /**
     * 先手阵营翻译键（五子棋：黑方；象棋：红方；国际象棋：白方）
     */
    public String getFirstSideKey() {
        return firstSideKey;
    }

    /**
     * 后手阵营翻译键（五子棋：白方；象棋：黑方；国际象棋：黑方）
     */
    public String getSecondSideKey() {
        return secondSideKey;
    }

    public String getSideKey(boolean isFirst) {
        return isFirst ? firstSideKey : secondSideKey;
    }
}
