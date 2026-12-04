package me.tuanzi.game.board;

/**
 * 棋盘对局阶段状态枚举。
 */
public enum BoardGamePhase {
    /**
     * 空闲态：尚无玩家入座开局
     */
    IDLE,
    /**
     * 等待态：房主已入座并设置好阵营与赌注（或友谊切磋），等待第二位玩家应战
     */
    WAITING,
    /**
     * 对局态：双方已锁定阵营与赌注，正在进行对战
     */
    PLAYING,
    /**
     * 结算态：对局已结束（胜/负/和），等待点击棋盒重置
     */
    FINISHED;

    public static BoardGamePhase fromOrdinal(int ordinal) {
        BoardGamePhase[] values = values();
        if (ordinal < 0 || ordinal >= values.length) {
            return IDLE;
        }
        return values[ordinal];
    }
}
