/*
 * Adapted from TouhouLittleMaid / anlingyi/xechat-idea (Apache License 2.0)
 */
package me.tuanzi.game.board.gomoku;

/**
 * 五子棋棋子点位数据结构。
 */
public class GomokuPoint {
    public static final int EMPTY = 0;
    public static final int BLACK = 1;
    public static final int WHITE = 2;
    public static final GomokuPoint NULL = new GomokuPoint(-1, -1, EMPTY);

    public final int x;
    public final int y;
    public int type;

    public GomokuPoint(int x, int y, int type) {
        this.x = x;
        this.y = y;
        this.type = type;
    }

    @Override
    public boolean equals(Object other) {
        if (other == null) {
            return false;
        } else if (this == other) {
            return true;
        } else if (other instanceof GomokuPoint otherPoint) {
            return otherPoint.x == this.x && otherPoint.y == this.y && otherPoint.type == this.type;
        } else {
            return false;
        }
    }

    @Override
    public int hashCode() {
        int result = x;
        result = 31 * result + y;
        result = 31 * result + type;
        return result;
    }

    @Override
    public String toString() {
        String side = type == BLACK ? "Black" : (type == WHITE ? "White" : "Empty");
        return side + "[" + x + "," + y + "]";
    }
}
