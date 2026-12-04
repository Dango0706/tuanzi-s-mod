package me.tuanzi.client.casino;

import me.tuanzi.casino.stats.CasinoStatsData;
import net.minecraft.client.Minecraft;

/**
 * 客户端赌场统计缓存。
 */
public final class CasinoStatsClientCache {
    private static CasinoStatsData.PlayerCasinoStats current = CasinoStatsData.PlayerCasinoStats.EMPTY;
    private static boolean synced;

    private CasinoStatsClientCache() {
    }

    public static CasinoStatsData.PlayerCasinoStats current() {
        return current;
    }

    public static boolean isSynced() {
        return synced;
    }

    public static void update(CasinoStatsData.PlayerCasinoStats stats) {
        current = stats == null ? CasinoStatsData.PlayerCasinoStats.EMPTY : stats;
        synced = true;
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui != null && mc.gui.screen() instanceof CasinoStatsRefreshable refreshable) {
            refreshable.tuanzis_mod$refreshCasinoStats();
        }
    }

    public static void clear() {
        current = CasinoStatsData.PlayerCasinoStats.EMPTY;
        synced = false;
    }
}
