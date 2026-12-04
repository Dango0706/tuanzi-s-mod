package me.tuanzi.game.board.ai;

/**
 * 通用棋类 AI 扩展接口（仅预留接口定义，供后续接入 AI 对手使用）。
 *
 * @param <S> 棋局状态快照类型（如二维数组或 FEN 字符串）
 * @param <M> 落子/走法表示类型
 */
public interface BoardGameAiProvider<S, M> {
    /**
     * 根据当前棋局状态与 AI 执子方计算推荐走法。
     *
     * @param state    当前棋局状态
     * @param aiIsFirst AI 是否执先手（五子棋黑、象棋红、国际象棋白）
     * @return 推荐走法；若无合法走法返回 null
     */
    M computeBestMove(S state, boolean aiIsFirst);

    /**
     * 获取该 AI 实现的难度描述或标识。
     */
    default String getAiId() {
        return "custom_ai";
    }
}
