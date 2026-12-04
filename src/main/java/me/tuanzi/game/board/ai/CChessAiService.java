package me.tuanzi.game.board.ai;

/**
 * 中国象棋 AI 预留接口（已移除 xqwlight 搜索与开局库实现，仅保留契约接口）。
 */
public interface CChessAiService extends BoardGameAiProvider<String, Integer> {
    /**
     * 根据当前 FEN 局面与搜索深度计算最佳走法。
     *
     * @param fen      中国象棋 FEN 局面字符串
     * @param maxDepth 最大搜索深度
     * @return 编码后的着法整数（参考 {@code CChessPosition.MOVE(src, dst)}），0 表示无着法
     */
    int computeBestMove(String fen, int maxDepth);

    @Override
    default Integer computeBestMove(String state, boolean aiIsFirst) {
        return computeBestMove(state, 4);
    }
}
