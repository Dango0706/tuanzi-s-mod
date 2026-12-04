/*
 * Adapted from TouhouLittleMaid / anlingyi/xechat-idea (Apache License 2.0)
 * AI implementation removed; interface retained for future AI integration.
 */
package me.tuanzi.game.board.ai;

import me.tuanzi.game.board.gomoku.GomokuPoint;
import me.tuanzi.game.board.gomoku.GomokuStatue;

/**
 * 五子棋 AI 预留接口（已移除原模组内置 AI 实现，仅保留契约接口）。
 */
public interface GomokuAiService extends BoardGameAiProvider<int[][], GomokuPoint> {
    /**
     * 获取 AI 落子位置
     *
     * @param chessData 已下棋子数据
     * @param point     对手最近落子位置
     * @return AI 计算出的落子点位
     */
    GomokuPoint getPoint(int[][] chessData, GomokuPoint point);

    /**
     * 获取棋局状态
     *
     * @param chessData 已下棋子数据
     * @param point     最新落子棋位
     * @return 棋局状态
     */
    GomokuStatue getStatue(int[][] chessData, GomokuPoint point);

    @Override
    default GomokuPoint computeBestMove(int[][] state, boolean aiIsFirst) {
        return getPoint(state, GomokuPoint.NULL);
    }

    /**
     * AI 配置参数容器
     */
    class AIConfig {
        private final int depth;
        private final int maxNodes;
        private final boolean debug;
        private final int vcx;
        private final int vcxDepth;

        public AIConfig(int depth, int maxNodes, boolean debug, int vcx, int vcxDepth) {
            this.depth = depth;
            this.maxNodes = maxNodes;
            this.debug = debug;
            this.vcx = vcx;
            this.vcxDepth = vcxDepth;
        }

        public int getDepth() {
            return depth;
        }

        public int getMaxNodes() {
            return maxNodes;
        }

        public boolean isDebug() {
            return debug;
        }

        public int getVcx() {
            return vcx;
        }

        public int getVcxDepth() {
            return vcxDepth;
        }
    }
}
