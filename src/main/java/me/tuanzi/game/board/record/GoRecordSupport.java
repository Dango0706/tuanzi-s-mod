package me.tuanzi.game.board.record;

import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * 围棋（Go）SGF 棋谱记录预留门面接口。
 * <p>
 * 后续实装围棋方块与规则引擎后，只需在对局结束时将走子列表（支持 Pass 虚手与自定义目数结果）传入此处即可直接导出至
 * {@code 棋谱/围棋/<先手>vs<后手>-<时间>.sgf}。
 */
public final class GoRecordSupport {
    private GoRecordSupport() {
    }

    /**
     * 生成标准围棋 SGF 字符串（GM[1]）。
     */
    public static String formatGoSgf(BoardRecordMetadata meta,
                                     int boardSize,
                                     @Nullable String komi,
                                     @Nullable String rules,
                                     @Nullable String customResult,
                                     List<SgfRecordWriter.SgfMove> moves) {
        return SgfRecordWriter.format(meta, SgfRecordWriter.SgfOptions.go(boardSize, komi, rules, customResult), moves);
    }

    /**
     * 保存一场围棋对局 SGF 棋谱到 {@code <serverDir>/棋谱/围棋/}。若步数为 0 则跳过返回 empty。
     */
    public static Optional<Path> saveGoMatch(Path serverDir,
                                             BoardRecordMetadata meta,
                                             int boardSize,
                                             @Nullable String komi,
                                             @Nullable String rules,
                                             @Nullable String customResult,
                                             List<SgfRecordWriter.SgfMove> moves) {
        return BoardGameRecordManager.saveGoRecord(serverDir, meta, boardSize, komi, rules, customResult, moves);
    }
}
