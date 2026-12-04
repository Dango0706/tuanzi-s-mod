package me.tuanzi.game.board.record;

import me.tuanzi.game.board.gomoku.GomokuRules;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 五子棋 RenLib 3.4 二进制 {@code .lib} 棋谱序列化器。
 * <p>
 * 严格遵循官方 {@code gomoku/RenLib} 格式定义：
 * <ul>
 *     <li>20 字节魔数头：{@code FF 'R' 'e' 'n' 'L' 'i' 'b' FF 03 04 FF...FF}</li>
 *     <li>根节点：{@code pos = 0x00}，{@code info = NO_MOVE (0x02) | COMMENT (0x08)}，附带 2 字节对齐注释</li>
 *     <li>走子节点：{@code pos = y * 16 + (x + 1)}，中间步 {@code info = 0x00}，末步叶子置 {@code RIGHT (0x40)}</li>
 * </ul>
 */
public final class RenLibWriter {
    public static final int HEADER_SIZE = 20;
    public static final int FLAG_DOWN = 0x80;
    public static final int FLAG_RIGHT = 0x40;
    public static final int FLAG_OLD_COMMENT = 0x20;
    public static final int FLAG_MARK = 0x10;
    public static final int FLAG_COMMENT = 0x08;
    public static final int FLAG_START = 0x04;
    public static final int FLAG_NO_MOVE = 0x02;
    public static final int FLAG_EXTENSION = 0x01;

    private static final DateTimeFormatter LIB_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private RenLibWriter() {
    }

    /**
     * 将五子棋走子列表编码为标准 RenLib 3.4 二进制字节数组。
     */
    public static byte[] encode(BoardRecordMetadata meta, List<SgfRecordWriter.SgfMove> moves) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(256);

        // 1. 写入 20 字节文件头（Major=3, Minor=4）
        byte[] header = new byte[]{
                (byte) 0xFF, 'R', 'e', 'n', 'L', 'i', 'b', (byte) 0xFF,
                0x03, 0x04,
                (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF,
                (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF
        };
        out.writeBytes(header);

        // 2. 写入带元信息注释的根节点（pos=0x00, info = NO_MOVE | COMMENT = 0x0A）
        String oneLine = meta.firstPlayerName() + " (Black) vs " + meta.secondPlayerName() + " (White) | " + meta.toPgnResult();
        String multiLine = "Result: " + meta.toSgfResult()
                + "\nTermination: " + meta.toTerminationText()
                + "\nWager: " + meta.wagerLabel()
                + "\nStart: " + LIB_TIME_FMT.format(meta.startTime())
                + "\nEnd: " + LIB_TIME_FMT.format(meta.endTime())
                + "\nGenerator: TuanzisMod " + meta.modVersion();

        byte rootInfo = (byte) (FLAG_NO_MOVE | FLAG_COMMENT);
        out.write(0x00);
        out.write(rootInfo);
        writeComment(out, oneLine, multiLine);

        // 3. 按顺序写入走子单链树，最后一个节点设置 RIGHT (0x40) 表示无子节点
        if (moves != null) {
            int count = moves.size();
            for (int i = 0; i < count; i++) {
                SgfRecordWriter.SgfMove move = moves.get(i);
                int x = move.x();
                int y = move.y();
                if (x < 0 || x >= GomokuRules.BOARD_SIZE || y < 0 || y >= GomokuRules.BOARD_SIZE) {
                    throw new IllegalArgumentException("RenLib gomoku coordinate out of bounds: (" + x + "," + y + ")");
                }
                int pos = y * 16 + (x + 1);
                int info = (i == count - 1) ? FLAG_RIGHT : 0x00;
                out.write(pos);
                out.write(info);
            }
        }
        return out.toByteArray();
    }

    /**
     * 按 RenLib {@code CRenLibDoc::WriteComment} / {@code WriteText} 写入单行与多行注释，并保证 2 字节偶对齐。
     */
    private static void writeComment(ByteArrayOutputStream out, String oneLine, String multiLine) {
        String cleanOne = stripNullChars(oneLine);
        String cleanMulti = stripNullChars(multiLine);

        byte[] oneBytes = cleanOne.getBytes(StandardCharsets.UTF_8);
        byte[] multiBytes = cleanMulti.getBytes(StandardCharsets.UTF_8);

        int len = 0;
        out.writeBytes(oneBytes);
        len += oneBytes.length;

        if (multiBytes.length > 0) {
            out.write(0x08);
            len += 1;
            out.writeBytes(multiBytes);
            len += multiBytes.length;
        }

        // 以 0x00 终止，若总长度为奇数再额外补一个 0x00 对齐 2 字节
        out.write(0x00);
        len += 1;
        if ((len & 1) != 0) {
            out.write(0x00);
        }
    }

    private static String stripNullChars(String raw) {
        return raw == null ? "" : raw.replace("\0", "");
    }
}
