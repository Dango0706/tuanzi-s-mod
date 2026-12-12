package me.tuanzi;

import fr.minevegas.casino.CasinoMachine;
import io.netty.buffer.Unpooled;
import me.tuanzi.casino.stats.CasinoRoundOutcome;
import me.tuanzi.casino.stats.CasinoStatsData;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CasinoStatsTest {
    private static final Identifier DIAMOND = Identifier.withDefaultNamespace("diamond");
    private static final Identifier EMERALD = Identifier.withDefaultNamespace("emerald");
    private static final Identifier GOLD_INGOT = Identifier.withDefaultNamespace("gold_ingot");
    private static final Identifier AIR = Identifier.withDefaultNamespace("air");

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();

        // 专用 JUnit 环境下物品 Holder 的默认数据组件未绑定，构造 ItemStack 会抛出
        // “Components not bound yet”。与仓库其余测试一致，为未绑定的物品补上默认组件。
        DataComponentMap defaultMap = DataComponentMap.builder()
                .set(DataComponents.MAX_STACK_SIZE, 64)
                .build();
        BuiltInRegistries.ITEM.listElements().forEach(ref -> {
            try {
                ref.components();
            } catch (NullPointerException e) {
                ref.bindComponents(defaultMap);
            }
        });
    }

    @Test
    @DisplayName("轮盘 2 倍赢：押 10 吐 20 => 胜 +1，bet=10, won=10, lost=0, net=+10")
    void testRouletteDoubleWin() {
        Optional<CasinoStatsData.RoundDelta> deltaOpt = CasinoStatsData.evaluateRound(
                Map.of(DIAMOND, 10L),
                Map.of(DIAMOND, 20L),
                CasinoRoundOutcome.WIN
        );
        assertTrue(deltaOpt.isPresent());
        CasinoStatsData.RoundDelta delta = deltaOpt.get();
        assertEquals(CasinoRoundOutcome.WIN, delta.outcome());
        CasinoStatsData.ItemStat stat = delta.itemDeltas().get(DIAMOND);
        assertEquals(new CasinoStatsData.ItemStat(10L, 10L, 0L), stat);
        assertEquals(10L, stat.netProfit());
    }

    @Test
    @DisplayName("全亏：押 10 吐 0 => 负 +1，bet=10, won=0, lost=10, net=-10")
    void testFullLoss() {
        Optional<CasinoStatsData.RoundDelta> deltaOpt = CasinoStatsData.evaluateRound(
                Map.of(DIAMOND, 10L),
                Map.of(),
                CasinoRoundOutcome.LOSS
        );
        assertTrue(deltaOpt.isPresent());
        CasinoStatsData.RoundDelta delta = deltaOpt.get();
        assertEquals(CasinoRoundOutcome.LOSS, delta.outcome());
        CasinoStatsData.ItemStat stat = delta.itemDeltas().get(DIAMOND);
        assertEquals(new CasinoStatsData.ItemStat(10L, 0L, 10L), stat);
        assertEquals(-10L, stat.netProfit());
    }

    @Test
    @DisplayName("部分返还（如转盘 x0.5）：押 10 吐 5 => 负 +1，bet=10, won=0, lost=5, net=-5")
    void testPartialRefundCountsAsLossWithNetLoss() {
        Optional<CasinoStatsData.RoundDelta> deltaOpt = CasinoStatsData.evaluateRound(
                Map.of(DIAMOND, 10L),
                Map.of(DIAMOND, 5L),
                CasinoRoundOutcome.LOSS
        );
        assertTrue(deltaOpt.isPresent());
        CasinoStatsData.RoundDelta delta = deltaOpt.get();
        assertEquals(CasinoRoundOutcome.LOSS, delta.outcome());
        CasinoStatsData.ItemStat stat = delta.itemDeltas().get(DIAMOND);
        assertEquals(new CasinoStatsData.ItemStat(10L, 0L, 5L), stat);
        assertEquals(-5L, stat.netProfit());
    }

    @Test
    @DisplayName("平局退注：押 10 吐 10 => 平 +1，bet=10, won=0, lost=0, net=0")
    void testPushRefund() {
        Optional<CasinoStatsData.RoundDelta> deltaOpt = CasinoStatsData.evaluateRound(
                Map.of(DIAMOND, 10L),
                Map.of(DIAMOND, 10L),
                CasinoRoundOutcome.PUSH
        );
        assertTrue(deltaOpt.isPresent());
        CasinoStatsData.RoundDelta delta = deltaOpt.get();
        assertEquals(CasinoRoundOutcome.PUSH, delta.outcome());
        CasinoStatsData.ItemStat stat = delta.itemDeltas().get(DIAMOND);
        assertEquals(new CasinoStatsData.ItemStat(10L, 0L, 0L), stat);
        assertEquals(0L, stat.netProfit());
    }

    @Test
    @DisplayName("21 点加倍赢与加倍输验证（按实际总投入含追加赌注计算）")
    void testBlackjackDoubleWinAndLoss() {
        // 押 8 加倍为 16，赢 x2 => 吐 32 => 胜 +1, bet=16, won=16, lost=0
        CasinoStatsData.RoundDelta winDelta = CasinoStatsData.evaluateRound(
                Map.of(EMERALD, 16L),
                Map.of(EMERALD, 32L),
                CasinoRoundOutcome.WIN
        ).orElseThrow();
        assertEquals(CasinoRoundOutcome.WIN, winDelta.outcome());
        assertEquals(new CasinoStatsData.ItemStat(16L, 16L, 0L), winDelta.itemDeltas().get(EMERALD));

        // 押 8 加倍为 16，输 => 吐 0 => 负 +1, bet=16, won=0, lost=16
        CasinoStatsData.RoundDelta lossDelta = CasinoStatsData.evaluateRound(
                Map.of(EMERALD, 16L),
                Map.of(),
                CasinoRoundOutcome.LOSS
        ).orElseThrow();
        assertEquals(CasinoRoundOutcome.LOSS, lossDelta.outcome());
        assertEquals(new CasinoStatsData.ItemStat(16L, 0L, 16L), lossDelta.itemDeltas().get(EMERALD));
    }

    @Test
    @DisplayName("弹珠台多球多槽同物品或混合盈亏：按净总额判定胜负平")
    void testPlinkoMultiBallMixedOutcome() {
        // 球1 押 4 钻石中 x2 吐 8，球2 押 4 绿宝石中 x0.25 吐 1 => 总投 8 吐 9 => WIN
        CasinoStatsData.RoundDelta delta = CasinoStatsData.evaluateRound(
                Map.of(DIAMOND, 4L, EMERALD, 4L),
                Map.of(DIAMOND, 8L, EMERALD, 1L),
                CasinoRoundOutcome.LOSS
        ).orElseThrow();
        assertEquals(CasinoRoundOutcome.WIN, delta.outcome());
        assertEquals(new CasinoStatsData.ItemStat(4L, 4L, 0L), delta.itemDeltas().get(DIAMOND));
        assertEquals(new CasinoStatsData.ItemStat(4L, 0L, 3L), delta.itemDeltas().get(EMERALD));
    }

    @Test
    @DisplayName("荷官之手跨物品派彩（profit=false 与 profit=true）统计验证")
    void testCrossItemCroupierExchange() {
        // profit=false：押 10 钻石，赢后直接派彩 20 金锭
        CasinoStatsData.RoundDelta fullConvert = CasinoStatsData.evaluateRound(
                Map.of(DIAMOND, 10L),
                Map.of(GOLD_INGOT, 20L),
                CasinoRoundOutcome.WIN
        ).orElseThrow();
        assertEquals(CasinoRoundOutcome.WIN, fullConvert.outcome());
        assertEquals(new CasinoStatsData.ItemStat(10L, 0L, 10L), fullConvert.itemDeltas().get(DIAMOND));
        assertEquals(new CasinoStatsData.ItemStat(0L, 20L, 0L), fullConvert.itemDeltas().get(GOLD_INGOT));

        // profit=true：押 10 钻石，退还 10 钻石本金 + 10 金锭利润
        CasinoStatsData.RoundDelta profitOnly = CasinoStatsData.evaluateRound(
                Map.of(DIAMOND, 10L),
                Map.of(DIAMOND, 10L, GOLD_INGOT, 10L),
                CasinoRoundOutcome.WIN
        ).orElseThrow();
        assertEquals(CasinoRoundOutcome.WIN, profitOnly.outcome());
        assertEquals(new CasinoStatsData.ItemStat(10L, 0L, 0L), profitOnly.itemDeltas().get(DIAMOND));
        assertEquals(new CasinoStatsData.ItemStat(0L, 10L, 0L), profitOnly.itemDeltas().get(GOLD_INGOT));
    }

    @Test
    @DisplayName("空注、空气过滤及 aggregateStacks 健壮性")
    void testEmptyAndAirFiltering() {
        assertTrue(CasinoStatsData.evaluateRound(Map.of(), Map.of(DIAMOND, 5L), CasinoRoundOutcome.WIN).isEmpty());
        assertTrue(CasinoStatsData.evaluateRound(Map.of(AIR, 10L, DIAMOND, 0L), Map.of(), CasinoRoundOutcome.LOSS).isEmpty());

        Map<Identifier, Long> aggregated = CasinoStatsData.aggregateStacks(List.of(
                ItemStack.EMPTY,
                new ItemStack(Items.AIR, 3),
                new ItemStack(Items.DIAMOND, 4),
                new ItemStack(Items.DIAMOND, 6)
        ));
        assertEquals(1, aggregated.size());
        assertEquals(10L, aggregated.get(DIAMOND));
    }

    @Test
    @DisplayName("大数 long 累加防溢出与多机器 computeTotal 汇总验证")
    void testLongOverflowClampingAndComputeTotal() {
        CasinoStatsData.ItemStat huge = new CasinoStatsData.ItemStat(Long.MAX_VALUE - 5L, 100L, 0L);
        CasinoStatsData.ItemStat merged = huge.merge(new CasinoStatsData.ItemStat(50L, 20L, 0L));
        assertEquals(Long.MAX_VALUE, merged.bet());
        assertEquals(120L, merged.won());

        CasinoStatsData.PlayerCasinoStats stats = CasinoStatsData.PlayerCasinoStats.EMPTY
                .withRound("roulette", CasinoStatsData.evaluateRound(Map.of(DIAMOND, 10L), Map.of(DIAMOND, 20L), null).orElseThrow())
                .withRound("slots", CasinoStatsData.evaluateRound(Map.of(DIAMOND, 5L), Map.of(), null).orElseThrow())
                .withRound("blackjack", CasinoStatsData.evaluateRound(Map.of(DIAMOND, 8L), Map.of(DIAMOND, 8L), null).orElseThrow());

        CasinoStatsData.MachineStats total = stats.computeTotal();
        assertEquals(3L, total.gamesPlayed());
        assertEquals(1L, total.wins());
        assertEquals(1L, total.losses());
        assertEquals(1L, total.pushes());
        assertEquals(1.0D / 3.0D, total.winRate(), 1e-9);
        assertEquals(new CasinoStatsData.ItemStat(23L, 10L, 5L), total.items().get(DIAMOND));
        assertEquals(5L, total.items().get(DIAMOND).netProfit());
    }

    @Test
    @DisplayName("Codec 序列化往返与 StreamCodec 网络编解码往返一致")
    void testCodecAndStreamCodecRoundTrip() {
        assertEquals(7, CasinoStatsData.MACHINE_TYPES.size());
        assertTrue(CasinoStatsData.MACHINE_TYPES.containsAll(CasinoMachine.TYPES));

        CasinoStatsData.PlayerCasinoStats original = CasinoStatsData.PlayerCasinoStats.EMPTY
                .withRound("roulette", CasinoStatsData.evaluateRound(Map.of(DIAMOND, 12L), Map.of(DIAMOND, 24L), null).orElseThrow())
                .withRound("wheel", CasinoStatsData.evaluateRound(Map.of(EMERALD, 8L), Map.of(EMERALD, 2L), null).orElseThrow());

        // Codec 往返
        Tag encodedTag = CasinoStatsData.PlayerCasinoStats.CODEC.encodeStart(NbtOps.INSTANCE, original).getOrThrow();
        CasinoStatsData.PlayerCasinoStats decodedFromNbt = CasinoStatsData.PlayerCasinoStats.CODEC.parse(NbtOps.INSTANCE, encodedTag).getOrThrow();
        assertEquals(original, decodedFromNbt);

        // StreamCodec 往返
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        CasinoStatsData.PlayerCasinoStats.STREAM_CODEC.encode(buf, original);
        CasinoStatsData.PlayerCasinoStats decodedFromBuf = CasinoStatsData.PlayerCasinoStats.STREAM_CODEC.decode(buf);
        assertEquals(original, decodedFromBuf);
        assertEquals(0, buf.readableBytes());
    }
}
