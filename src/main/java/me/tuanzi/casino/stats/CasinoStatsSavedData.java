package me.tuanzi.casino.stats;

import com.mojang.serialization.Codec;
import me.tuanzi.Tuanzis_mod;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 玩家赌场统计的存档持久化数据（保存于主世界 DataStorage）。
 */
public final class CasinoStatsSavedData extends SavedData {
    private static final Codec<CasinoStatsSavedData> CODEC = Codec.unboundedMap(Codec.STRING, CasinoStatsData.PlayerCasinoStats.CODEC)
            .xmap(CasinoStatsSavedData::new, data -> Map.copyOf(data.players));

    private static final SavedDataType<CasinoStatsSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "casino_stats"),
            CasinoStatsSavedData::new,
            CODEC,
            DataFixTypes.LEVEL
    );

    private final Map<String, CasinoStatsData.PlayerCasinoStats> players = new LinkedHashMap<>();

    public CasinoStatsSavedData() {
    }

    private CasinoStatsSavedData(Map<String, CasinoStatsData.PlayerCasinoStats> data) {
        if (data != null) {
            this.players.putAll(data);
        }
    }

    public static CasinoStatsSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public CasinoStatsData.PlayerCasinoStats getStats(@Nullable UUID playerUuid) {
        if (playerUuid == null) {
            return CasinoStatsData.PlayerCasinoStats.EMPTY;
        }
        return this.players.getOrDefault(playerUuid.toString(), CasinoStatsData.PlayerCasinoStats.EMPTY);
    }

    public void recordRound(UUID playerUuid, String machineType, CasinoStatsData.RoundDelta delta) {
        String key = playerUuid.toString();
        CasinoStatsData.PlayerCasinoStats updated = this.getStats(playerUuid).withRound(machineType, delta);
        this.players.put(key, updated);
        this.setDirty();
    }

    public void reset(UUID playerUuid, @Nullable String machineType) {
        String key = playerUuid.toString();
        CasinoStatsData.PlayerCasinoStats current = this.players.get(key);
        if (current == null) {
            return;
        }
        CasinoStatsData.PlayerCasinoStats updated = current.resetMachine(machineType);
        if (!updated.hasAnyData()) {
            this.players.remove(key);
        } else {
            this.players.put(key, updated);
        }
        this.setDirty();
    }
}
