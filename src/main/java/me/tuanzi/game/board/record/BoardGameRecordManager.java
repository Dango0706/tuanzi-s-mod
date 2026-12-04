package me.tuanzi.game.board.record;

import me.tuanzi.game.board.BoardGameType;
import me.tuanzi.util.ModLog;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * 棋盘对局棋谱统一导出、目录归档、文件名合法化与防重名管理器。
 */
public final class BoardGameRecordManager {
    public static final String ROOT_DIR_NAME = "棋谱";
    public static final String SUBDIR_CCHESS = "中国象棋";
    public static final String SUBDIR_WCHESS = "国际象棋";
    public static final String SUBDIR_GOMOKU = "五子棋";
    public static final String SUBDIR_GO = "围棋";
    public static final Charset CCHESS_PGN_CHARSET = Charset.forName("GBK");

    private static final Logger FALLBACK_LOGGER = LoggerFactory.getLogger("TuanzisMod");
    private static final DateTimeFormatter FILE_TIME_FMT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final Pattern INVALID_FILENAME_CHARS = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]");

    private BoardGameRecordManager() {
    }

    /**
     * 按服务器目录与棋种静默保存对局棋谱；若 0 步空局则跳过并返回空列表。
     */
    public static List<Path> saveRecord(Path serverDir, BoardGameType gameType,
                                        BoardRecordMetadata meta, List<String> moveHistory) {
        if (serverDir == null || gameType == null || meta == null) {
            return Collections.emptyList();
        }
        if (moveHistory == null || moveHistory.isEmpty()) {
            logDebug("【棋谱】跳过 0 步空对局记录: type=" + gameType.getId()
                    + ", first=" + meta.firstPlayerName() + ", second=" + meta.secondPlayerName());
            return Collections.emptyList();
        }

        try {
            return switch (gameType) {
                case CCHESS -> {
                    Path dir = resolveSubDir(serverDir, SUBDIR_CCHESS);
                    String content = PgnRecordWriter.formatCChess(meta, moveHistory);
                    Path target = writeText(dir, buildBaseFileName(meta), "pgn", content, CCHESS_PGN_CHARSET);
                    logDebug("【棋谱】中国象棋棋谱已保存(编码=GBK): " + target + " (总步数=" + moveHistory.size() + ")");
                    yield List.of(target);
                }
                case WCHESS -> {
                    Path dir = resolveSubDir(serverDir, SUBDIR_WCHESS);
                    String content = PgnRecordWriter.formatWChess(meta, moveHistory);
                    Path target = writeUtf8(dir, buildBaseFileName(meta), "pgn", content);
                    logDebug("【棋谱】国际象棋棋谱已保存: " + target + " (总步数=" + moveHistory.size() + ")");
                    yield List.of(target);
                }
                case GOMOKU -> {
                    List<SgfRecordWriter.SgfMove> moves = parseGomokuMoves(moveHistory);
                    if (moves.isEmpty()) {
                        logDebug("【棋谱】五子棋有效着法为空，跳过保存");
                        yield Collections.emptyList();
                    }
                    Path dir = resolveSubDir(serverDir, SUBDIR_GOMOKU);
                    Files.createDirectories(dir);
                    String baseName = resolveUniqueBaseName(dir, buildBaseFileName(meta), "sgf", "lib");
                    Path sgfPath = dir.resolve(baseName + ".sgf");
                    Path libPath = dir.resolve(baseName + ".lib");

                    String sgfContent = SgfRecordWriter.format(meta, SgfRecordWriter.SgfOptions.gomoku(), moves);
                    byte[] libBytes = RenLibWriter.encode(meta, moves);

                    Files.writeString(sgfPath, sgfContent, StandardCharsets.UTF_8);
                    Files.write(libPath, libBytes);
                    logDebug("【棋谱】五子棋棋谱已保存(.sgf + .lib): " + sgfPath + ", " + libPath
                            + " (总步数=" + moves.size() + ")");
                    yield List.of(sgfPath, libPath);
                }
            };
        } catch (Exception e) {
            FALLBACK_LOGGER.error("Failed to save board game record for type={} players={} vs {}",
                    gameType.getId(), meta.firstPlayerName(), meta.secondPlayerName(), e);
            return Collections.emptyList();
        }
    }

    /**
     * 围棋（Go）SGF 棋谱导出保存入口（预留给后续围棋方块接入）。
     */
    public static Optional<Path> saveGoRecord(Path serverDir,
                                              BoardRecordMetadata meta,
                                              int boardSize,
                                              @Nullable String komi,
                                              @Nullable String rules,
                                              @Nullable String customResult,
                                              List<SgfRecordWriter.SgfMove> moves) {
        if (serverDir == null || meta == null || moves == null || moves.isEmpty()) {
            logDebug("【棋谱】跳过 0 步围棋对局记录");
            return Optional.empty();
        }
        try {
            Path dir = resolveSubDir(serverDir, SUBDIR_GO);
            String sgf = SgfRecordWriter.format(meta, SgfRecordWriter.SgfOptions.go(boardSize, komi, rules, customResult), moves);
            Path target = writeUtf8(dir, buildBaseFileName(meta), "sgf", sgf);
            logDebug("【棋谱】围棋棋谱已保存: " + target + " (总步数=" + moves.size() + ")");
            return Optional.of(target);
        } catch (Exception e) {
            FALLBACK_LOGGER.error("Failed to save Go SGF record for players={} vs {}",
                    meta.firstPlayerName(), meta.secondPlayerName(), e);
            return Optional.empty();
        }
    }

    /**
     * 解析 {@code <serverDir>/棋谱/<subDir>} 目录（规范化相对路径以兼容 MC {@code Path.of("")}）。
     */
    public static Path resolveSubDir(Path serverDir, String subDir) {
        return serverDir.toAbsolutePath().normalize()
                .resolve(ROOT_DIR_NAME)
                .resolve(subDir);
    }

    /**
     * 生成基础文件名：{@code <先手>vs<后手>-<yyyyMMdd-HHmmss>}。
     */
    public static String buildBaseFileName(BoardRecordMetadata meta) {
        String p1 = sanitizeFileNamePart(meta.firstPlayerName());
        String p2 = sanitizeFileNamePart(meta.secondPlayerName());
        String time = FILE_TIME_FMT.format(meta.endTime());
        return p1 + "vs" + p2 + "-" + time;
    }

    /**
     * 清洗文件名片段中的非法字符、首尾空白与末尾点号；为空则回退 "Player"。
     */
    public static String sanitizeFileNamePart(@Nullable String raw) {
        if (raw == null) {
            return "Player";
        }
        String replaced = INVALID_FILENAME_CHARS.matcher(raw.trim()).replaceAll("_");
        while (replaced.endsWith(".")) {
            replaced = replaced.substring(0, replaced.length() - 1).trim();
        }
        return replaced.isEmpty() ? "Player" : replaced;
    }

    /**
     * 查找不会与任何目标扩展名产生文件名冲突的基础文件名，冲突时依次追加 {@code _1}、{@code _2}...。
     */
    public static String resolveUniqueBaseName(Path dir, String baseName, String... extensions) {
        if (!hasAnyConflict(dir, baseName, extensions)) {
            return baseName;
        }
        int suffix = 1;
        while (true) {
            String candidate = baseName + "_" + suffix;
            if (!hasAnyConflict(dir, candidate, extensions)) {
                return candidate;
            }
            suffix++;
        }
    }

    private static boolean hasAnyConflict(Path dir, String baseName, String... extensions) {
        for (String ext : extensions) {
            if (Files.exists(dir.resolve(baseName + "." + ext))) {
                return true;
            }
        }
        return false;
    }

    private static Path writeUtf8(Path dir, String baseName, String ext, String content) throws IOException {
        return writeText(dir, baseName, ext, content, StandardCharsets.UTF_8);
    }

    private static Path writeText(Path dir, String baseName, String ext, String content, Charset charset) throws IOException {
        Files.createDirectories(dir);
        String unique = resolveUniqueBaseName(dir, baseName, ext);
        Path target = dir.resolve(unique + "." + ext);
        // 使用 String.getBytes(charset) 替代 Files.writeString，避免 GBK 下非映射字符触发 UnmappableCharacterException
        Files.write(target, content.getBytes(charset));
        return target;
    }

    private static List<SgfRecordWriter.SgfMove> parseGomokuMoves(List<String> rawHistory) {
        List<SgfRecordWriter.SgfMove> result = new ArrayList<>(rawHistory.size());
        for (int i = 0; i < rawHistory.size(); i++) {
            String token = rawHistory.get(i);
            if (token == null || token.isBlank()) {
                continue;
            }
            String[] parts = token.trim().split(",");
            if (parts.length != 2) {
                continue;
            }
            int x = Integer.parseInt(parts[0].trim());
            int y = Integer.parseInt(parts[1].trim());
            boolean isBlack = (result.size() % 2) == 0;
            result.add(new SgfRecordWriter.SgfMove(isBlack, x, y));
        }
        return result;
    }

    private static void logDebug(String message) {
        try {
            ModLog.debug(message);
        } catch (Throwable ignored) {
            // 纯 JUnit 环境未启动 FabricLoader 时安全降级到 SLF4J
            FALLBACK_LOGGER.debug(message);
        }
    }
}
