/*
 * Adapted from XiangQi Wizard Light (xqwlight) - GNU General Public License v2
 * Copyright (C) 2004-2008 www.elephantbase.net
 */
package me.tuanzi.game.board.cchess;

/**
 * 中国象棋规则核心所需的最小伪随机（RC4）工具，用于生成 Zobrist 哈希键值。
 */
public final class CChessUtilCore {
    private CChessUtilCore() {
    }

    public static class RC4 {
        public final int[] state = new int[256];
        public int x;
        public int y;

        public RC4(byte[] key) {
            x = 0;
            y = 0;
            for (int i = 0; i < 256; i++) {
                state[i] = i;
            }
            int j = 0;
            for (int i = 0; i < 256; i++) {
                j = (j + state[i] + key[i % key.length]) & 0xff;
                swap(i, j);
            }
        }

        public void swap(int i, int j) {
            int t = state[i];
            state[i] = state[j];
            state[j] = t;
        }

        public int nextByte() {
            x = (x + 1) & 0xff;
            y = (y + state[x]) & 0xff;
            swap(x, y);
            int t = (state[x] + state[y]) & 0xff;
            return state[t];
        }

        public int nextLong() {
            int n0 = nextByte();
            int n1 = nextByte();
            int n2 = nextByte();
            int n3 = nextByte();
            return n0 + (n1 << 8) + (n2 << 16) + (n3 << 24);
        }
    }
}
