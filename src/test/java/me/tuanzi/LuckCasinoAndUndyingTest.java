package me.tuanzi;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.minevegas.casino.BlackjackBias;
import fr.minevegas.casino.BlackjackRound;
import fr.minevegas.casino.BlackjackShoe;
import fr.minevegas.casino.CasinoOdds;
import fr.minevegas.casino.FortuneWheelGame;
import fr.minevegas.casino.PlinkoGame;
import fr.minevegas.casino.PokerBias;
import fr.minevegas.casino.PokerRound;
import fr.minevegas.casino.SlotMachineGame;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class LuckCasinoAndUndyingTest {

    @Test
    @DisplayName("验证 CasinoOdds.applyLuck 公式：每 +1 幸运 +0.25%，每 -1 幸运 -0.25%，钳位 [0, 1]")
    void testApplyLuckFormula() {
        assertEquals(0.50D, CasinoOdds.applyLuck(0.50D, 0.0D), 1e-9);
        assertEquals(0.50125D, CasinoOdds.applyLuck(0.50D, 0.5D), 1e-9);
        assertEquals(0.5025D, CasinoOdds.applyLuck(0.50D, 1.0D), 1e-9);
        assertEquals(0.505D, CasinoOdds.applyLuck(0.50D, 2.0D), 1e-9);
        assertEquals(0.4975D, CasinoOdds.applyLuck(0.50D, -1.0D), 1e-9);
        assertEquals(0.495D, CasinoOdds.applyLuck(0.50D, -2.0D), 1e-9);
        assertEquals(1.0D, CasinoOdds.applyLuck(0.50D, 500.0D), 1e-9);
        assertEquals(0.0D, CasinoOdds.applyLuck(0.10D, -100.0D), 1e-9);
    }

    @Test
    @DisplayName("验证各赌场概率机器在幸运加成与霉运减成下的实际统计胜率偏移")
    void testCasinoOddsLuckMonteCarlo() {
        int trials = 20_000;
        Random rngHigh = new Random(12345L);
        Random rngLow = new Random(12345L);

        // 轮盘红色（自然胜率 18/37 ≈ 48.65%），+20 幸运 => +5% (53.65%)，-20 幸运 => -5% (43.65%)
        int redHighWins = 0;
        int redLowWins = 0;
        for (int i = 0; i < trials; i++) {
            int pocketH = CasinoOdds.roulette(0, -1, 20.0D, rngHigh::nextDouble, rngHigh::nextInt);
            if (pocketH != 0 && (pocketH & 1) == 1) redHighWins++;
            int pocketL = CasinoOdds.roulette(0, -1, -20.0D, rngLow::nextDouble, rngLow::nextInt);
            if (pocketL != 0 && (pocketL & 1) == 1) redLowWins++;
        }
        assertEquals(18.0D / 37.0D + 0.05D, (double) redHighWins / trials, 0.02D);
        assertEquals(18.0D / 37.0D - 0.05D, (double) redLowWins / trials, 0.02D);

        // 轮盘绿色（自然胜率 1/37 ≈ 2.70%），按 1/18 缩放后，+20 幸运 => 1/37 + 0.05/18，-20 幸运 => 1/37 - 0.05/18
        int greenHighWins = 0;
        int greenLowWins = 0;
        for (int i = 0; i < trials; i++) {
            if (CasinoOdds.roulette(2, -1, 20.0D, rngHigh::nextDouble, rngHigh::nextInt) == 0) greenHighWins++;
            if (CasinoOdds.roulette(2, -1, -20.0D, rngLow::nextDouble, rngLow::nextInt) == 0) greenLowWins++;
        }
        assertEquals(1.0D / 37.0D + 0.05D / 18.0D, (double) greenHighWins / trials, 0.005D);
        assertEquals(1.0D / 37.0D - 0.05D / 18.0D, (double) greenLowWins / trials, 0.005D);

        // 赛鸭（自然胜率 25%），+20 幸运 => 30%，-20 幸运 => 20%
        int derbyHighWins = 0;
        int derbyLowWins = 0;
        for (int i = 0; i < trials; i++) {
            if (CasinoOdds.derby(2, -1, 20.0D, rngHigh::nextDouble, rngHigh::nextInt) == 2) derbyHighWins++;
            if (CasinoOdds.derby(2, -1, -20.0D, rngLow::nextDouble, rngLow::nextInt) == 2) derbyLowWins++;
        }
        assertEquals(0.30D, (double) derbyHighWins / trials, 0.02D);
        assertEquals(0.20D, (double) derbyLowWins / trials, 0.02D);

        // 老虎机（自然胜率 140/512 ≈ 27.34%），+20 幸运 => 32.34%，-20 幸运 => 22.34%
        int slotsHighWins = 0;
        int slotsLowWins = 0;
        for (int i = 0; i < trials; i++) {
            if (SlotMachineGame.evaluate(CasinoOdds.slots(-1, 20.0D, rngHigh::nextDouble, rngHigh::nextInt)).multiplier() > 1) slotsHighWins++;
            if (SlotMachineGame.evaluate(CasinoOdds.slots(-1, -20.0D, rngLow::nextDouble, rngLow::nextInt)).multiplier() > 1) slotsLowWins++;
        }
        assertEquals(140.0D / 512.0D + 0.05D, (double) slotsHighWins / trials, 0.02D);
        assertEquals(140.0D / 512.0D - 0.05D, (double) slotsLowWins / trials, 0.02D);

        // 幸运转盘（自然胜率 28/64 = 43.75%）与弹珠台（自然胜率 74/256 ≈ 28.91%）
        int wheelHighWins = 0;
        int plinkoLowWins = 0;
        for (int i = 0; i < trials; i++) {
            if (FortuneWheelGame.quarters(CasinoOdds.wheel(-1, 20.0D, rngHigh::nextDouble, rngHigh::nextInt)) > 4) wheelHighWins++;
            if (PlinkoGame.quarters(PlinkoGame.pocketOf(CasinoOdds.plinko(-1, -20.0D, rngLow::nextDouble, rngLow::nextInt))) > 4) plinkoLowWins++;
        }
        assertEquals(28.0D / 64.0D + 0.05D, (double) wheelHighWins / trials, 0.02D);
        assertEquals(74.0D / 256.0D - 0.05D, (double) plinkoLowWins / trials, 0.02D);
    }

    @Test
    @DisplayName("验证轮盘绿色 1/18 缩放及全机台按实际公式动态计算胜率与 RTP（无硬截断）")
    void testRouletteGreenScalingAndActualRtp() {
        // 1. 轮盘红/黑与绿在各级幸运下 RTP 严格一致；+20.0 幸运下实际 RTP 自然超过 100%（无硬截断）
        for (double luck : new double[]{0.0D, 0.5D, 1.0D, 2.0D, 20.0D, -2.0D}) {
            double redWin = CasinoOdds.rouletteWinProbability(0, -1, luck);
            double greenWin = CasinoOdds.rouletteWinProbability(2, -1, luck);
            double redRtp = 2.0D * redWin;
            double greenRtp = 36.0D * greenWin;
            assertEquals(redRtp, greenRtp, 1e-9, "luck=" + luck + " 时轮盘红/黑与绿 RTP 应一致");
        }
        assertEquals(1.0D / 37.0D + (2.0D / 18.0D) * 0.0025D, CasinoOdds.rouletteWinProbability(2, -1, 2.0D), 1e-12);
        assertEquals(36.0D / 37.0D + 0.10D, 2.0D * CasinoOdds.rouletteWinProbability(0, -1, 20.0D), 1e-9);
        assertEquals(36.0D / 37.0D + 0.10D, 36.0D * CasinoOdds.rouletteWinProbability(2, -1, 20.0D), 1e-9);

        // 2. 祥瑞 IV (+2.0 幸运) 下全部 7 款机台的实际胜率与实际 RTP 校验
        double luck4 = 2.0D;
        assertEquals(18.0D / 37.0D + 0.005D, CasinoOdds.rouletteWinProbability(0, -1, luck4), 1e-12);
        assertTrue(2.0D * CasinoOdds.rouletteWinProbability(0, -1, luck4) < 1.0D);

        double derbyWin = CasinoOdds.derbyWinProbability(-1, luck4);
        assertEquals(0.255D, derbyWin, 1e-12);
        assertEquals(3.0D * 0.255D + (1.0D - 0.255D) / 3.0D, 3.0D * derbyWin + (1.0D - derbyWin) / 3.0D, 1e-12);

        double slotsWin = CasinoOdds.slotsWinProbability(-1, luck4);
        assertEquals(140.0D / 512.0D + 0.005D, slotsWin, 1e-12);
        assertTrue(slotsWin * (SlotMachineGame.expectedReturn() / (140.0D / 512.0D)) < 1.0D);

        assertEquals(28.0D / 64.0D + 0.005D, CasinoOdds.wheelWinProbability(-1, luck4), 1e-12);
        assertEquals(74.0D / 256.0D + 0.005D, CasinoOdds.plinkoWinProbability(-1, luck4), 1e-12);

        // 21 点在 +2.0 幸运下实际胜率 +0.5%，实际 RTP 约为 100.48% (> 1.0)
        double bjBias = BlackjackBias.effectiveBias(0, luck4);
        assertTrue(BlackjackBias.estimatedReturn(bjBias) > 1.0D);

        // 德州扑克在 +2.0 幸运下实际胜率 +0.5%，实际 RTP 约为 99.77% (< 1.0)
        double pkBias = PokerBias.effectiveBias(0, luck4);
        assertTrue(PokerBias.estimatedReturn(pkBias) < 1.0D);

        // 3. 赛鸭管理员自定义胜率不受硬截断干扰
        assertEquals(0.205D, CasinoOdds.derbyWinProbability(20, 2.0D), 1e-9);
        assertEquals(0.325D, CasinoOdds.derbyWinProbability(20, 50.0D), 1e-9);
        assertEquals(0.805D, CasinoOdds.derbyWinProbability(80, 2.0D), 1e-9);
        assertEquals(0.75D, CasinoOdds.derbyWinProbability(80, -20.0D), 1e-9);
    }

    @Test
    @DisplayName("验证 BlackjackBias 与 PokerBias 幸运反演精度及零幸运兼容（无硬截断）")
    void testBlackjackAndPokerBiasLuck() {
        assertEquals(0.0D, BlackjackBias.effectiveBias(0, 0.0D), 1e-9);
        assertEquals(15.0D, BlackjackBias.effectiveBias(15, 0.0D), 1e-9);
        assertEquals(0.0D, PokerBias.effectiveBias(0, 0.0D), 1e-9);

        // Blackjack +2 幸运 (+0.5% 胜率)，实际 RTP 约 100.48% (> 1.0)
        double bjBiasPos = BlackjackBias.effectiveBias(0, 2.0D);
        assertEquals(BlackjackBias.estimatedWins(0) + 0.005D, BlackjackBias.estimatedWins(bjBiasPos), 1e-6);
        assertTrue(BlackjackBias.estimatedReturn(bjBiasPos) > 1.0D);

        // Blackjack -2 幸运 (-0.5% 胜率)
        double bjBiasNeg = BlackjackBias.effectiveBias(0, -2.0D);
        assertEquals(BlackjackBias.estimatedWins(0) - 0.005D, BlackjackBias.estimatedWins(bjBiasNeg), 1e-6);

        // Poker +2.0 幸运 (+0.5% 胜率，RTP < 1.0)，+10.0 幸运 (+2.5% 胜率，RTP > 1.0)
        double pkBiasPos = PokerBias.effectiveBias(0, 2.0D);
        assertEquals(PokerBias.estimatedWins(0) + 0.005D, PokerBias.estimatedWins(pkBiasPos), 1e-6);
        assertTrue(PokerBias.estimatedReturn(pkBiasPos) < 1.0D);

        double pkBiasHigh = PokerBias.effectiveBias(0, 10.0D);
        assertEquals(PokerBias.estimatedWins(0) + 0.025D, PokerBias.estimatedWins(pkBiasHigh), 1e-6);
        assertTrue(PokerBias.estimatedReturn(pkBiasHigh) > 1.0D);

        double pkBiasNeg = PokerBias.effectiveBias(0, -1.5D);
        assertEquals(PokerBias.estimatedWins(0) - 0.00375D, PokerBias.estimatedWins(pkBiasNeg), 1e-6);

        // 确保双精度 Bias 构造器在 Round 与 Shoe 中运行正常
        BlackjackShoe shoe = new BlackjackShoe(new Random(7L));
        assertDoesNotThrow(() -> {
            BlackjackRound bjRound = new BlackjackRound(shoe, new BlackjackRound.Listener() {
                @Override public void cardDealt(boolean toDealer, int index, int value, boolean faceUp, int at) {}
                @Override public void holeCardRevealed(int value, int at) {}
                @Override public void turnOpened(int deadline, int at) {}
                @Override public void phaseChanged(BlackjackRound.Phase next, int at) {}
                @Override public void decided(BlackjackRound.Result result, int at) {}
                @Override public void reaction(BlackjackRound.Reaction reaction, int at) {}
                @Override public void cleared(int at) {}
            }, bjBiasPos);
            for (int i = 0; i < 150; i++) bjRound.tick();

            PokerRound pkRound = new PokerRound(shoe, new PokerRound.Listener() {
                @Override public void cardDealt(boolean toDealer, int index, int value, boolean faceUp, int at) {}
                @Override public void holeCardRevealed(int index, int value, int at) {}
                @Override public void turnOpened(int deadline, int at) {}
                @Override public void phaseChanged(PokerRound.Phase next, int at) {}
                @Override public void decided(PokerRound.Result result, int at) {}
                @Override public void reaction(BlackjackRound.Reaction reaction, int at) {}
                @Override public void cleared(int at) {}
            }, pkBiasNeg);
            for (int i = 0; i < 150; i++) pkRound.tick();
        });
    }

    @Test
    @DisplayName("验证 DataGen 生成的祥瑞与厄兆附魔 JSON、标签及中英文翻译完整性")
    void testGeneratedEnchantmentAndLangIntegrity() throws Exception {
        Path genRoot = Paths.get("src", "main", "generated");
        assertTrue(Files.exists(genRoot), "DataGen 输出目录必须存在");

        // 1. 附魔定义检查
        for (String[] pair : new String[][]{{"auspicious", "0.5"}, {"ill_omen", "-0.5"}}) {
            Path enchFile = genRoot.resolve("data/tuanzis_mod/enchantment/" + pair[0] + ".json");
            assertTrue(Files.exists(enchFile), "缺少附魔 JSON: " + enchFile);
            JsonObject obj = JsonParser.parseString(Files.readString(enchFile)).getAsJsonObject();
            assertEquals(5, obj.get("weight").getAsInt(), pair[0] + " 稀有度权重应为 UNCOMMON(5)");
            assertEquals(4, obj.get("max_level").getAsInt(), pair[0] + " 最大等级应为 IV(4)");
            assertEquals("#minecraft:enchantable/head_armor", obj.get("supported_items").getAsString());
            assertEquals("#tuanzis_mod:exclusive_luck_omen", obj.get("exclusive_set").getAsString());

            JsonObject attr = obj.getAsJsonObject("effects")
                    .getAsJsonArray("minecraft:attributes").get(0).getAsJsonObject();
            assertEquals("minecraft:luck", attr.get("attribute").getAsString());
            assertEquals(Double.parseDouble(pair[1]), attr.getAsJsonObject("amount").get("base").getAsDouble(), 1e-6);
            assertEquals(Double.parseDouble(pair[1]), attr.getAsJsonObject("amount").get("per_level_above_first").getAsDouble(), 1e-6);
        }

        // 2. 标签检查
        String curseJson = Files.readString(genRoot.resolve("data/minecraft/tags/enchantment/curse.json"));
        assertTrue(curseJson.contains("tuanzis_mod:ill_omen"), "curse.json 必须包含厄兆");
        assertFalse(curseJson.contains("tuanzis_mod:auspicious"), "curse.json 不应包含祥瑞");

        String tableJson = Files.readString(genRoot.resolve("data/minecraft/tags/enchantment/in_enchanting_table.json"));
        assertTrue(tableJson.contains("tuanzis_mod:auspicious"), "in_enchanting_table.json 必须包含祥瑞");
        assertTrue(tableJson.contains("tuanzis_mod:ill_omen"), "in_enchanting_table.json 必须包含厄兆");

        String exclJson = Files.readString(genRoot.resolve("data/tuanzis_mod/tags/enchantment/exclusive_luck_omen.json"));
        JsonArray values = JsonParser.parseString(exclJson).getAsJsonObject().getAsJsonArray("values");
        assertEquals(2, values.size(), "互斥组应包含祥瑞和厄兆两个附魔");

        // 3. 中英文翻译检查
        for (String lang : new String[]{"zh_cn", "en_us"}) {
            String langContent = Files.readString(genRoot.resolve("assets/tuanzis_mod/lang/" + lang + ".json"));
            assertTrue(langContent.contains("\"enchantment.tuanzis_mod.auspicious\""));
            assertTrue(langContent.contains("\"enchantment.tuanzis_mod.ill_omen\""));
            assertTrue(langContent.contains("\"jei.tuanzis_mod.auspicious.description\""));
            assertTrue(langContent.contains("\"jei.tuanzis_mod.ill_omen.description\""));
        }
    }
}
