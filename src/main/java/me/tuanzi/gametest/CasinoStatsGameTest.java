package me.tuanzi.gametest;

import fr.minevegas.casino.CasinoPayoutTarget;
import fr.minevegas.casino.FortuneWheelBlock;
import fr.minevegas.casino.FortuneWheelBlockEntity;
import fr.minevegas.casino.PlinkoBlock;
import fr.minevegas.casino.PlinkoBlockEntity;
import fr.minevegas.casino.RouletteBlock;
import fr.minevegas.casino.RouletteBlockEntity;
import fr.minevegas.casino.RouletteMod;
import fr.minevegas.casino.SlotMachineBlock;
import fr.minevegas.casino.SlotMachineBlockEntity;
import fr.minevegas.casino.SlotMachinePart;
import me.tuanzi.casino.stats.CasinoRoundOutcome;
import me.tuanzi.casino.stats.CasinoStatsData;
import me.tuanzi.casino.stats.CasinoStatsManager;
import me.tuanzi.casino.stats.CasinoStatsSavedData;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.UUID;

/**
 * 赌场统计系统 GameTest 测试集：验证机器结算延迟防剧透、中途破坏补记防重、多机器汇总与重置。
 */
public class CasinoStatsGameTest {
    private static final Identifier DIAMOND_ID = BuiltInRegistries.ITEM.getKey(Items.DIAMOND);
    private static final Identifier EMERALD_ID = BuiltInRegistries.ITEM.getKey(Items.EMERALD);

    private static void assertTrue(GameTestHelper helper, boolean cond, String msg) {
        if (!cond) {
            helper.fail(Component.literal(msg));
        }
    }

    @GameTest(maxTicks = 400)
    public void testRouletteDelayedRecordAndBreakFallback(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        UUID playerId = UUID.randomUUID();

        for (int x = 0; x <= 3; x++) {
            for (int z = 0; z <= 3; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, RouletteMod.TABLE.defaultBlockState().setValue(RouletteBlock.PART, 0));
        RouletteBlockEntity roulette = helper.getBlockEntity(pos, RouletteBlockEntity.class);
        assertTrue(helper, roulette != null, "RouletteBlockEntity 应存在");

        // 第 1 局：押红色 4 钻石，强制停在 1（红色，×2 吐 8）
        roulette.bets().setItem(0, new ItemStack(Items.DIAMOND, 4));
        roulette.start(null, 1);
        roulette.payoutTarget(new CasinoPayoutTarget(playerId.toString(), 0, 0));
        assertTrue(helper, roulette.isSpinning(), "轮盘应进入旋转状态");

        // 开转瞬间不得提前记录统计（防剧透）
        assertTrue(helper, CasinoStatsManager.getPlayerStats(server, playerId).machine("roulette").isEmpty(),
                "开转瞬间不应提前写入赌场统计");

        int resultTick = roulette.plan().resultTick();
        helper.runAfterDelay(resultTick + 2, () -> {
            CasinoStatsData.MachineStats afterWin = CasinoStatsManager.getPlayerStats(server, playerId).machine("roulette");
            assertTrue(helper, afterWin.gamesPlayed() == 1 && afterWin.wins() == 1 && afterWin.losses() == 0,
                    "轮盘揭晓后应记录 1 胜，实际: " + afterWin);
            assertTrue(helper, new CasinoStatsData.ItemStat(4L, 4L, 0L).equals(afterWin.items().get(DIAMOND_ID)),
                    "轮盘赢 1 局物品统计应为 bet=4, won=4, lost=0，实际: " + afterWin.items().get(DIAMOND_ID));

            // 等待派彩吐完后开启第 2 局并在中途破坏方块：押红色 5 钻石，强制停在 2（黑色，全输）
            helper.runAfterDelay(15, () -> {
                roulette.bets().setItem(0, new ItemStack(Items.DIAMOND, 5));
                roulette.start(null, 2);
                roulette.payoutTarget(new CasinoPayoutTarget(playerId.toString(), 0, 0));
                assertTrue(helper, roulette.isSpinning(), "第 2 局轮盘应进入旋转状态");

                helper.runAfterDelay(3, () -> {
                    // 破坏方块触发 onTableBroken 补记且不重复
                    helper.setBlock(pos, Blocks.AIR);
                    CasinoStatsData.MachineStats afterBreak = CasinoStatsManager.getPlayerStats(server, playerId).machine("roulette");
                    assertTrue(helper, afterBreak.gamesPlayed() == 2 && afterBreak.wins() == 1 && afterBreak.losses() == 1,
                            "中途破坏后应补记第 2 局负场，实际: " + afterBreak);
                    assertTrue(helper, new CasinoStatsData.ItemStat(9L, 4L, 5L).equals(afterBreak.items().get(DIAMOND_ID)),
                            "破坏补记后物品累计应为 bet=9, won=4, lost=5，实际: " + afterBreak.items().get(DIAMOND_ID));
                    helper.succeed();
                });
            });
        });
    }

    @GameTest(maxTicks = 400)
    public void testSlotWheelPlinkoStatsAccuracy(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        UUID playerId = UUID.randomUUID();

        for (int x = 0; x <= 6; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }

        // 1. 老虎机：押 2 钻石，强制 [0, 0, 0] -> 777 头奖 ×100 -> bet=2, won=198
        BlockPos slotPos = new BlockPos(1, 1, 1);
        BlockState slotBase = RouletteMod.SLOT_MACHINE.defaultBlockState().setValue(SlotMachineBlock.FACING, Direction.SOUTH);
        helper.setBlock(slotPos, slotBase.setValue(SlotMachineBlock.HALF, SlotMachinePart.LOWER));
        helper.setBlock(slotPos.above(), slotBase.setValue(SlotMachineBlock.HALF, SlotMachinePart.UPPER));
        helper.setBlock(slotPos.above(2), slotBase.setValue(SlotMachineBlock.HALF, SlotMachinePart.TOP));
        SlotMachineBlockEntity slotBe = helper.getBlockEntity(slotPos, SlotMachineBlockEntity.class);
        assertTrue(helper, slotBe != null, "SlotMachineBlockEntity 应存在");

        slotBe.bets().setItem(0, new ItemStack(Items.DIAMOND, 2));
        slotBe.start(null, new int[]{0, 0, 0});
        slotBe.payoutTarget(new CasinoPayoutTarget(playerId.toString(), 0, 0));
        int slotDelay = slotBe.plan().resultTick() + 2;

        // 2. 幸运转盘：押 4 绿宝石，强制停在段 5（quarters=1，×0.25 退 1）-> LOSS, bet=4, won=0, lost=3
        BlockPos wheelPos = new BlockPos(3, 2, 1);
        helper.setBlock(wheelPos, RouletteMod.FORTUNE_WHEEL.defaultBlockState().setValue(FortuneWheelBlock.PART, 4));
        FortuneWheelBlockEntity wheelBe = helper.getBlockEntity(wheelPos, FortuneWheelBlockEntity.class);
        assertTrue(helper, wheelBe != null, "FortuneWheelBlockEntity 应存在");

        wheelBe.bets().setItem(0, new ItemStack(Items.EMERALD, 4));
        wheelBe.start(null, 5);
        wheelBe.payoutTarget(new CasinoPayoutTarget(playerId.toString(), 0, 0));
        int wheelDelay = wheelBe.plan().resultTick() + 2;

        // 3. 弹珠台：押 4 钻石，path=0 -> pocket 0 -> quarters=32 (×8 -> 吐 32) -> WIN, bet=4, won=28
        BlockPos plinkoPos = new BlockPos(5, 2, 1);
        helper.setBlock(plinkoPos, RouletteMod.PLINKO.defaultBlockState().setValue(PlinkoBlock.PART, 4));
        PlinkoBlockEntity plinkoBe = helper.getBlockEntity(plinkoPos, PlinkoBlockEntity.class);
        assertTrue(helper, plinkoBe != null, "PlinkoBlockEntity 应存在");

        plinkoBe.bets().setItem(0, new ItemStack(Items.DIAMOND, 4));
        plinkoBe.start(null, new int[]{0});
        plinkoBe.payoutTarget(new CasinoPayoutTarget(playerId.toString(), 0, 0));
        int plinkoDelay = plinkoBe.plan().resultTick() + 2;

        int maxWait = Math.max(slotDelay, Math.max(wheelDelay, plinkoDelay)) + 4;
        helper.runAfterDelay(maxWait, () -> {
            CasinoStatsData.PlayerCasinoStats all = CasinoStatsManager.getPlayerStats(server, playerId);
            CasinoStatsData.MachineStats slotsStats = all.machine("slots");
            CasinoStatsData.MachineStats wheelStats = all.machine("wheel");
            CasinoStatsData.MachineStats plinkoStats = all.machine("plinko");

            assertTrue(helper, slotsStats.wins() == 1 && new CasinoStatsData.ItemStat(2L, 198L, 0L).equals(slotsStats.items().get(DIAMOND_ID)),
                    "老虎机统计不匹配: " + slotsStats);
            assertTrue(helper, wheelStats.losses() == 1 && new CasinoStatsData.ItemStat(4L, 0L, 3L).equals(wheelStats.items().get(EMERALD_ID)),
                    "幸运转盘部分返还统计不匹配: " + wheelStats);
            assertTrue(helper, plinkoStats.wins() == 1 && new CasinoStatsData.ItemStat(4L, 28L, 0L).equals(plinkoStats.items().get(DIAMOND_ID)),
                    "弹珠台统计不匹配: " + plinkoStats);

            CasinoStatsData.MachineStats total = all.computeTotal();
            assertTrue(helper, total.gamesPlayed() == 3 && total.wins() == 2 && total.losses() == 1 && total.pushes() == 0,
                    "三台机器总汇总局数不匹配: " + total);
            assertTrue(helper, new CasinoStatsData.ItemStat(6L, 226L, 0L).equals(total.items().get(DIAMOND_ID)),
                    "三台机器钻石汇总不匹配: " + total.items().get(DIAMOND_ID));

            helper.succeed();
        });
    }

    @GameTest
    public void testAllSevenMachinesSummaryAndReset(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        UUID playerId = UUID.randomUUID();

        // 验证 7 种机器类型均可通过 SavedData 正常累计、汇总并重置
        for (String type : CasinoStatsData.MACHINE_TYPES) {
            CasinoStatsManager.recordRound(
                    level,
                    playerId,
                    type,
                    List.of(new ItemStack(Items.DIAMOND, 2)),
                    List.of(new ItemStack(Items.DIAMOND, 4)),
                    CasinoRoundOutcome.WIN
            );
        }
        CasinoStatsManager.recordRound(
                level,
                playerId,
                "blackjack",
                List.of(new ItemStack(Items.EMERALD, 5)),
                List.of(new ItemStack(Items.EMERALD, 5)),
                CasinoRoundOutcome.PUSH
        );

        CasinoStatsData.PlayerCasinoStats stats = CasinoStatsSavedData.get(server).getStats(playerId);
        CasinoStatsData.MachineStats total = stats.computeTotal();
        assertTrue(helper, total.gamesPlayed() == 8 && total.wins() == 7 && total.pushes() == 1 && total.losses() == 0,
                "7 台机器 + 1 平局汇总应为 8 局 7 胜 1 平，实际: " + total);
        assertTrue(helper, new CasinoStatsData.ItemStat(14L, 14L, 0L).equals(total.items().get(DIAMOND_ID)),
                "钻石汇总应为 bet=14, won=14, lost=0");
        assertTrue(helper, new CasinoStatsData.ItemStat(5L, 0L, 0L).equals(total.items().get(EMERALD_ID)),
                "绿宝石平局汇总应为 bet=5, won=0, lost=0");

        // 重置单台机器
        CasinoStatsManager.reset(server, playerId, "blackjack");
        CasinoStatsData.PlayerCasinoStats afterSingleReset = CasinoStatsManager.getPlayerStats(server, playerId);
        assertTrue(helper, afterSingleReset.machine("blackjack").isEmpty(), "重置 blackjack 后该机器应为空");
        assertTrue(helper, afterSingleReset.computeTotal().gamesPlayed() == 6, "重置 blackjack 后剩余应为 6 局");

        // 全部重置
        CasinoStatsManager.reset(server, playerId, "all");
        assertTrue(helper, !CasinoStatsManager.getPlayerStats(server, playerId).hasAnyData(), "全部重置后应无任何统计数据");

        helper.succeed();
    }
}
