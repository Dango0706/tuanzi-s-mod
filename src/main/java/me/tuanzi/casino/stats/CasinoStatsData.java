package me.tuanzi.casino.stats;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fr.minevegas.casino.CasinoMachine;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 赌场统计数据结构、Codec 与净盈亏纯计算逻辑。
 */
public final class CasinoStatsData {
    public static final List<String> MACHINE_TYPES = CasinoMachine.TYPES;
    private static final Identifier AIR_ID = BuiltInRegistries.ITEM.getKey(Items.AIR);

    private CasinoStatsData() {
    }

    /**
     * 单个物品在赌场中的下注、净赢得与净输掉统计。
     */
    public record ItemStat(long bet, long won, long lost) {
        public static final ItemStat EMPTY = new ItemStat(0L, 0L, 0L);

        public static final Codec<ItemStat> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.optionalFieldOf("bet", 0L).forGetter(ItemStat::bet),
                Codec.LONG.optionalFieldOf("won", 0L).forGetter(ItemStat::won),
                Codec.LONG.optionalFieldOf("lost", 0L).forGetter(ItemStat::lost)
        ).apply(instance, ItemStat::new));

        public static final StreamCodec<FriendlyByteBuf, ItemStat> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, ItemStat::bet,
                ByteBufCodecs.VAR_LONG, ItemStat::won,
                ByteBufCodecs.VAR_LONG, ItemStat::lost,
                ItemStat::new
        );

        public ItemStat {
            bet = Math.max(0L, bet);
            won = Math.max(0L, won);
            lost = Math.max(0L, lost);
        }

        /**
         * 净盈亏 = 净赢得 - 净输掉。
         */
        public long netProfit() {
            return this.won - this.lost;
        }

        public boolean isEmpty() {
            return this.bet == 0L && this.won == 0L && this.lost == 0L;
        }

        public ItemStat merge(ItemStat other) {
            if (other == null || other.isEmpty()) {
                return this;
            }
            return new ItemStat(
                    addExactClamped(this.bet, other.bet),
                    addExactClamped(this.won, other.won),
                    addExactClamped(this.lost, other.lost)
            );
        }
    }

    /**
     * 单个机器类型（或总计）的战绩与物品统计。
     */
    public record MachineStats(long gamesPlayed, long wins, long losses, long pushes, Map<Identifier, ItemStat> items) {
        public static final MachineStats EMPTY = new MachineStats(0L, 0L, 0L, 0L, Map.of());

        public static final Codec<MachineStats> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.optionalFieldOf("gamesPlayed", 0L).forGetter(MachineStats::gamesPlayed),
                Codec.LONG.optionalFieldOf("wins", 0L).forGetter(MachineStats::wins),
                Codec.LONG.optionalFieldOf("losses", 0L).forGetter(MachineStats::losses),
                Codec.LONG.optionalFieldOf("pushes", 0L).forGetter(MachineStats::pushes),
                Codec.unboundedMap(Identifier.CODEC, ItemStat.CODEC).optionalFieldOf("items", Map.of()).forGetter(MachineStats::items)
        ).apply(instance, MachineStats::new));

        public static final StreamCodec<FriendlyByteBuf, MachineStats> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, MachineStats::gamesPlayed,
                ByteBufCodecs.VAR_LONG, MachineStats::wins,
                ByteBufCodecs.VAR_LONG, MachineStats::losses,
                ByteBufCodecs.VAR_LONG, MachineStats::pushes,
                ByteBufCodecs.map(LinkedHashMap::new, Identifier.STREAM_CODEC, ItemStat.STREAM_CODEC), MachineStats::items,
                MachineStats::new
        );

        public MachineStats {
            gamesPlayed = Math.max(0L, gamesPlayed);
            wins = Math.max(0L, wins);
            losses = Math.max(0L, losses);
            pushes = Math.max(0L, pushes);
            if (items == null || items.isEmpty()) {
                items = Map.of();
            } else {
                Map<Identifier, ItemStat> copy = new LinkedHashMap<>();
                for (Map.Entry<Identifier, ItemStat> entry : items.entrySet()) {
                    if (entry.getKey() != null && entry.getValue() != null && !entry.getValue().isEmpty()) {
                        copy.put(entry.getKey(), entry.getValue());
                    }
                }
                items = Collections.unmodifiableMap(copy);
            }
        }

        public boolean isEmpty() {
            return this.gamesPlayed == 0L && this.wins == 0L && this.losses == 0L && this.pushes == 0L && this.items.isEmpty();
        }

        /**
         * 胜率（0.0 ~ 1.0）。
         */
        public double winRate() {
            return this.gamesPlayed <= 0L ? 0.0D : (double) this.wins / (double) this.gamesPlayed;
        }

        public MachineStats withRound(CasinoRoundOutcome outcome, Map<Identifier, ItemStat> deltas) {
            long nextGames = addExactClamped(this.gamesPlayed, 1L);
            long nextWins = outcome == CasinoRoundOutcome.WIN ? addExactClamped(this.wins, 1L) : this.wins;
            long nextLosses = outcome == CasinoRoundOutcome.LOSS ? addExactClamped(this.losses, 1L) : this.losses;
            long nextPushes = outcome == CasinoRoundOutcome.PUSH ? addExactClamped(this.pushes, 1L) : this.pushes;
            Map<Identifier, ItemStat> merged = mergeItemMaps(this.items, deltas);
            return new MachineStats(nextGames, nextWins, nextLosses, nextPushes, merged);
        }

        public MachineStats merge(MachineStats other) {
            if (other == null || other.isEmpty()) {
                return this;
            }
            return new MachineStats(
                    addExactClamped(this.gamesPlayed, other.gamesPlayed),
                    addExactClamped(this.wins, other.wins),
                    addExactClamped(this.losses, other.losses),
                    addExactClamped(this.pushes, other.pushes),
                    mergeItemMaps(this.items, other.items)
            );
        }
    }

    /**
     * 单个玩家的全部赌场统计（按机器类型索引）。
     */
    public record PlayerCasinoStats(Map<String, MachineStats> machines) {
        public static final PlayerCasinoStats EMPTY = new PlayerCasinoStats(Map.of());

        public static final Codec<PlayerCasinoStats> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.unboundedMap(Codec.STRING, MachineStats.CODEC).optionalFieldOf("machines", Map.of()).forGetter(PlayerCasinoStats::machines)
        ).apply(instance, PlayerCasinoStats::new));

        public static final StreamCodec<FriendlyByteBuf, PlayerCasinoStats> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.map(LinkedHashMap::new, ByteBufCodecs.STRING_UTF8, MachineStats.STREAM_CODEC),
                PlayerCasinoStats::machines,
                PlayerCasinoStats::new
        );

        public PlayerCasinoStats {
            if (machines == null || machines.isEmpty()) {
                machines = Map.of();
            } else {
                Map<String, MachineStats> copy = new LinkedHashMap<>();
                for (Map.Entry<String, MachineStats> entry : machines.entrySet()) {
                    if (entry.getKey() != null && entry.getValue() != null && !entry.getValue().isEmpty()) {
                        copy.put(entry.getKey(), entry.getValue());
                    }
                }
                machines = Collections.unmodifiableMap(copy);
            }
        }

        public MachineStats machine(String type) {
            return this.machines.getOrDefault(type, MachineStats.EMPTY);
        }

        /**
         * 动态汇总全部机器类型的统计数据。
         */
        public MachineStats computeTotal() {
            MachineStats total = MachineStats.EMPTY;
            for (MachineStats ms : this.machines.values()) {
                total = total.merge(ms);
            }
            return total;
        }

        public boolean hasAnyData() {
            for (MachineStats ms : this.machines.values()) {
                if (!ms.isEmpty()) {
                    return true;
                }
            }
            return false;
        }

        public PlayerCasinoStats withRound(String machineType, RoundDelta delta) {
            Map<String, MachineStats> next = new LinkedHashMap<>(this.machines);
            MachineStats updated = next.getOrDefault(machineType, MachineStats.EMPTY)
                    .withRound(delta.outcome(), delta.itemDeltas());
            next.put(machineType, updated);
            return new PlayerCasinoStats(next);
        }

        public PlayerCasinoStats resetMachine(@Nullable String machineType) {
            if (machineType == null || machineType.isEmpty() || "all".equals(machineType)) {
                return EMPTY;
            }
            if (!this.machines.containsKey(machineType)) {
                return this;
            }
            Map<String, MachineStats> next = new LinkedHashMap<>(this.machines);
            next.remove(machineType);
            return next.isEmpty() ? EMPTY : new PlayerCasinoStats(next);
        }
    }

    /**
     * 单局结算产生的统计增量。
     */
    public record RoundDelta(CasinoRoundOutcome outcome, Map<Identifier, ItemStat> itemDeltas) {
    }

    /**
     * 按净盈亏口径评估单局赌场统计增量。
     */
    public static java.util.Optional<RoundDelta> evaluateRound(
            Map<Identifier, Long> rawWagered,
            Map<Identifier, Long> rawPayout,
            @Nullable CasinoRoundOutcome fallbackOutcome
    ) {
        Map<Identifier, Long> wagered = sanitizeItemCounts(rawWagered);
        if (wagered.isEmpty()) {
            return java.util.Optional.empty();
        }
        Map<Identifier, Long> payout = sanitizeItemCounts(rawPayout);

        Set<Identifier> allItems = new LinkedHashSet<>(wagered.keySet());
        allItems.addAll(payout.keySet());

        Map<Identifier, ItemStat> itemDeltas = new LinkedHashMap<>();
        long totalWager = 0L;
        long totalPayout = 0L;
        for (Identifier id : allItems) {
            long w = wagered.getOrDefault(id, 0L);
            long p = payout.getOrDefault(id, 0L);
            totalWager = addExactClamped(totalWager, w);
            totalPayout = addExactClamped(totalPayout, p);

            long net = p - w;
            long won = net > 0L ? net : 0L;
            long lost = net < 0L ? -net : 0L;
            ItemStat delta = new ItemStat(w, won, lost);
            if (!delta.isEmpty()) {
                itemDeltas.put(id, delta);
            }
        }

        CasinoRoundOutcome outcome;
        if (payout.isEmpty() || wagered.keySet().containsAll(payout.keySet())) {
            if (totalPayout > totalWager) {
                outcome = CasinoRoundOutcome.WIN;
            } else if (totalPayout == totalWager) {
                outcome = CasinoRoundOutcome.PUSH;
            } else {
                outcome = CasinoRoundOutcome.LOSS;
            }
        } else {
            // 荷官之手跨物品转换派彩时，依机器规则结果作为基准
            outcome = fallbackOutcome != null ? fallbackOutcome : (payout.isEmpty() ? CasinoRoundOutcome.LOSS : CasinoRoundOutcome.WIN);
        }

        return java.util.Optional.of(new RoundDelta(outcome, Collections.unmodifiableMap(itemDeltas)));
    }

    /**
     * 将 ItemStack 集合聚合为物品 ID -> 数量映射，自动忽略空栈与空气。
     */
    public static Map<Identifier, Long> aggregateStacks(@Nullable Collection<ItemStack> stacks) {
        if (stacks == null || stacks.isEmpty()) {
            return Map.of();
        }
        Map<Identifier, Long> result = new LinkedHashMap<>();
        for (ItemStack stack : stacks) {
            if (stack == null || stack.isEmpty() || stack.is(Items.AIR)) {
                continue;
            }
            Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (!AIR_ID.equals(id)) {
                result.merge(id, (long) stack.getCount(), CasinoStatsData::addExactClamped);
            }
        }
        return result;
    }

    private static Map<Identifier, Long> sanitizeItemCounts(@Nullable Map<Identifier, Long> input) {
        if (input == null || input.isEmpty()) {
            return Map.of();
        }
        Map<Identifier, Long> clean = new LinkedHashMap<>();
        for (Map.Entry<Identifier, Long> entry : input.entrySet()) {
            Identifier id = entry.getKey();
            Long count = entry.getValue();
            if (id != null && !AIR_ID.equals(id) && count != null && count > 0L) {
                clean.merge(id, count, CasinoStatsData::addExactClamped);
            }
        }
        return clean;
    }

    private static Map<Identifier, ItemStat> mergeItemMaps(Map<Identifier, ItemStat> a, Map<Identifier, ItemStat> b) {
        if (a.isEmpty()) {
            return b;
        }
        if (b.isEmpty()) {
            return a;
        }
        Map<Identifier, ItemStat> merged = new LinkedHashMap<>(a);
        for (Map.Entry<Identifier, ItemStat> entry : b.entrySet()) {
            merged.merge(entry.getKey(), entry.getValue(), ItemStat::merge);
        }
        return merged;
    }

    private static long addExactClamped(long a, long b) {
        try {
            return Math.addExact(a, b);
        } catch (ArithmeticException e) {
            return Long.MAX_VALUE;
        }
    }
}
