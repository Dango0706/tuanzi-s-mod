package me.tuanzi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.minevegas.casino.BlackjackCards;
import fr.minevegas.casino.BlackjackRound;
import fr.minevegas.casino.BlackjackShoe;
import fr.minevegas.casino.CroupierHandItem;
import fr.minevegas.casino.FortuneWheelGame;
import fr.minevegas.casino.MineVegas;
import fr.minevegas.casino.PlinkoGame;
import fr.minevegas.casino.PokerHands;
import fr.minevegas.casino.RouletteMod;
import fr.minevegas.casino.SlotMachineGame;
import fr.minevegas.casinodeco.CasinoBarAndDecor;
import fr.minevegas.casinodeco.CasinoDecoMod;
import fr.minevegas.casinosound.CasinoSoundMod;
import me.tuanzi.init.ModBlocks;
import me.tuanzi.init.ModItems;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MineVegasMergeTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ModBlocks.initialize();
        ModItems.initialize();
        MineVegas.init();
    }

    @Test
    @DisplayName("验证 MineVegas Casino 核心方块、物品、实体与音效均已按原命名空间注册")
    void testRegistriesPreserved() {
        assertTrue(BuiltInRegistries.BLOCK.containsKey(Identifier.fromNamespaceAndPath("roulettecasino", "roulette_table")));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(Identifier.fromNamespaceAndPath("roulettecasino", "blackjack_table")));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(Identifier.fromNamespaceAndPath("roulettecasino", "poker_table")));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(Identifier.fromNamespaceAndPath("roulettecasino", "duck_derby")));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(Identifier.fromNamespaceAndPath("roulettecasino", "slot_machine")));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(Identifier.fromNamespaceAndPath("roulettecasino", "fortune_wheel")));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(Identifier.fromNamespaceAndPath("roulettecasino", "plinko")));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(Identifier.fromNamespaceAndPath("roulettecasino", "dealer_station")));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(Identifier.fromNamespaceAndPath("casinodeco", "casino_sofa")));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(Identifier.fromNamespaceAndPath("casinodeco", "walnut_bar")));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(Identifier.fromNamespaceAndPath("casinosound", "casino_speaker")));

        assertSame(RouletteMod.TABLE_ITEM, BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("roulettecasino", "roulette_table")));
        assertSame(RouletteMod.CASINO_GUIDE, BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("roulettecasino", "casino_guide")));
        assertSame(CroupierHandItem.ITEM, BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("roulettecasino", "croupier_hand")));
        assertSame(CasinoDecoMod.SOFA_ITEM, BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("casinodeco", "casino_sofa")));
        assertSame(CasinoBarAndDecor.CHIP_CASE.asItem(), BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("casinodeco", "chip_case")));
        assertSame(CasinoSoundMod.SPEAKER_ITEM, BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("casinosound", "casino_speaker")));

        assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.fromNamespaceAndPath("roulettecasino", "casino_seat")));
        assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.fromNamespaceAndPath("casinodeco", "sofa_seat")));
        assertTrue(BuiltInRegistries.VILLAGER_PROFESSION.containsKey(Identifier.fromNamespaceAndPath("roulettecasino", "croupier")));
        assertTrue(BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(Identifier.fromNamespaceAndPath("roulettecasino", "casino")));
        assertNotNull(CasinoSoundMod.TRACKS[0]);
    }

    @Test
    @DisplayName("验证 Blackjack 点数计算与状态机正常推进")
    void testBlackjackLogic() {
        // Ace(0) + King(12) => 21 Blackjack
        assertEquals(21, BlackjackCards.total(List.of(0, 12)));
        assertTrue(BlackjackCards.isBlackjack(List.of(0, 12)));
        assertTrue(BlackjackCards.isSoft(List.of(0, 5)));
        // Ace(0) + 10(9) + 5(4) => Ace 自动折算为 1，总计 16
        assertEquals(16, BlackjackCards.total(List.of(0, 9, 4)));
        assertFalse(BlackjackCards.isSoft(List.of(0, 9, 4)));

        BlackjackShoe shoe = new BlackjackShoe(new Random(42L));
        BlackjackRound round = new BlackjackRound(shoe, new BlackjackRound.Listener() {
            @Override public void cardDealt(boolean toDealer, int index, int value, boolean faceUp, int at) {}
            @Override public void holeCardRevealed(int value, int at) {}
            @Override public void turnOpened(int deadline, int at) {}
            @Override public void phaseChanged(BlackjackRound.Phase next, int at) {}
            @Override public void decided(BlackjackRound.Result result, int at) {}
            @Override public void reaction(BlackjackRound.Reaction reaction, int at) {}
            @Override public void cleared(int at) {}
        });

        for (int i = 0; i < 200 && round.phase() == BlackjackRound.Phase.DEALING; i++) {
            round.tick();
        }
        assertTrue(
                round.phase() == BlackjackRound.Phase.PLAYER_TURN
                        || round.phase() == BlackjackRound.Phase.DEALER_TURN
                        || round.phase() == BlackjackRound.Phase.RESULT
                        || round.isOver(),
                "发牌阶段应在规定 Tick 内进入玩家回合或结算阶段"
        );
    }

    @Test
    @DisplayName("验证 PokerHands 牌型判定与大小排序")
    void testPokerHandsRanking() {
        // card = suit * 13 + rank (0=A, 9=10, 10=J, 11=Q, 12=K)
        int royalFlush = PokerHands.score(List.of(0, 9, 10, 11, 12));
        int fourOfAKind = PokerHands.score(List.of(0, 13, 26, 39, 12));
        int fullHouse = PokerHands.score(List.of(12, 25, 38, 11, 24));
        int highCard = PokerHands.score(List.of(1, 16, 31, 46, 10));

        assertEquals(PokerHands.ROYAL_FLUSH, PokerHands.category(royalFlush));
        assertEquals(PokerHands.FOUR_OF_A_KIND, PokerHands.category(fourOfAKind));
        assertEquals(PokerHands.FULL_HOUSE, PokerHands.category(fullHouse));
        assertEquals(PokerHands.HIGH_CARD, PokerHands.category(highCard));
        assertTrue(royalFlush > fourOfAKind && fourOfAKind > fullHouse && fullHouse > highCard);
        assertTrue(PokerHands.qualifies(fullHouse));
        assertFalse(PokerHands.qualifies(highCard));
    }

    @Test
    @DisplayName("验证老虎机、幸运转盘与弹珠台数值表合法性")
    void testMachinePayoutTables() {
        assertEquals(100, SlotMachineGame.evaluate(SlotMachineGame.SEVEN, SlotMachineGame.SEVEN, SlotMachineGame.SEVEN).multiplier());
        assertEquals(SlotMachineGame.Kind.JACKPOT, SlotMachineGame.evaluate(SlotMachineGame.SEVEN, SlotMachineGame.SEVEN, SlotMachineGame.SEVEN).kind());
        assertEquals(2, SlotMachineGame.evaluate(SlotMachineGame.CHERRY, SlotMachineGame.LEMON, SlotMachineGame.BELL).multiplier());

        assertEquals(20, FortuneWheelGame.quarters(0));
        assertEquals(FortuneWheelGame.Kind.JACKPOT, FortuneWheelGame.evaluate(0).kind());
        assertEquals(8, FortuneWheelGame.quarters(9));

        assertEquals(32, PlinkoGame.quarters(PlinkoGame.pocketOf(0)));
        assertEquals(32, PlinkoGame.quarters(PlinkoGame.pocketOf(255)));
        assertEquals(PlinkoGame.Kind.JACKPOT, PlinkoGame.kindOf(32));
    }

    @Test
    @DisplayName("验证 DataGen 生成的 #roulettecasino:bets 标签包含全部矿物及本模组全套筹码且不含钱币")
    void testGeneratedBetsAndMinecraftTags() throws IOException {
        Path betsPath = Path.of("src/main/generated/data/roulettecasino/tags/item/bets.json");
        assertTrue(Files.exists(betsPath), "应通过 DataGen 生成 bets.json");

        JsonObject betsJson = JsonParser.parseString(Files.readString(betsPath)).getAsJsonObject();
        JsonArray values = betsJson.getAsJsonArray("values");
        Set<String> idSet = new HashSet<>();
        for (JsonElement element : values) {
            idSet.add(element.getAsString());
        }

        // 原版 18 种默认赌注物品
        assertTrue(idSet.contains("minecraft:diamond"));
        assertTrue(idSet.contains("minecraft:emerald_block"));
        assertTrue(idSet.contains("minecraft:netherite_ingot"));

        // 本模组全部 15 种钱币默认不应出现在 #roulettecasino:bets 中
        assertEquals(15, ModItems.COINS.size());
        for (Item coin : ModItems.COINS) {
            String key = BuiltInRegistries.ITEM.getKey(coin).toString();
            assertFalse(idSet.contains(key), "#roulettecasino:bets 不应默认包含钱币: " + key);
        }
        // 本模组全部 8 种筹码默认应在 #roulettecasino:bets 中
        assertEquals(8, ModBlocks.CHIPS.size());
        for (Block chip : ModBlocks.CHIPS) {
            String key = BuiltInRegistries.ITEM.getKey(chip.asItem()).toString();
            assertTrue(idSet.contains(key), "#roulettecasino:bets 缺少筹码: " + key);
        }
        assertEquals(26, idSet.size(), "#roulettecasino:bets 默认条目数应为 18 原版 + 8 筹码 = 26");

        // POI 标签与方块挖掘标签合并校验
        Path poiPath = Path.of("src/main/generated/data/minecraft/tags/point_of_interest_type/acquirable_job_site.json");
        assertTrue(Files.exists(poiPath), "应通过 DataGen 生成 acquirable_job_site.json");
        assertTrue(Files.readString(poiPath).contains("roulettecasino:dealer_station"));

        Path pickaxePath = Path.of("src/main/generated/data/minecraft/tags/block/mineable/pickaxe.json");
        assertTrue(Files.exists(pickaxePath));
        String pickaxeContent = Files.readString(pickaxePath);
        assertTrue(pickaxeContent.contains("tuanzis_mod:block_breaker"));
        assertTrue(pickaxeContent.contains("casinodeco:ivory_marble"));

        Path axePath = Path.of("src/main/generated/data/minecraft/tags/block/mineable/axe.json");
        assertTrue(Files.exists(axePath));
        assertTrue(Files.readString(axePath).contains("casinodeco:casino_sofa"));

        // 确保未残留手动 static minecraft tag 冲突文件
        assertFalse(Files.exists(Path.of("src/main/resources/data/roulettecasino/tags/item/bets.json")));
        assertFalse(Files.exists(Path.of("src/main/resources/data/minecraft")));
    }

    @Test
    @DisplayName("验证 fabric.mod.json 正确声明 Mixin、JEI 插件、GameTest 与互斥标识")
    void testFabricModMetadata() throws IOException {
        JsonObject modJson = JsonParser.parseString(Files.readString(Path.of("src/main/resources/fabric.mod.json"))).getAsJsonObject();
        assertEquals("tuanzis_mod", modJson.get("id").getAsString());

        JsonObject entrypoints = modJson.getAsJsonObject("entrypoints");
        String jeiPlugins = entrypoints.getAsJsonArray("jei_mod_plugin").toString();
        assertTrue(jeiPlugins.contains("me.tuanzi.jei.TuanzisJeiPlugin"));
        assertTrue(jeiPlugins.contains("fr.minevegas.casino.CasinoJeiPlugin"));

        String mixins = modJson.getAsJsonArray("mixins").toString();
        assertTrue(mixins.contains("roulettecasino.mixins.json"));
        assertTrue(mixins.contains("casinosound.client.mixins.json"));

        JsonObject breaks = modJson.getAsJsonObject("breaks");
        assertNotNull(breaks);
        assertTrue(breaks.has("roulettecasino"));
        assertTrue(breaks.has("casinodeco"));
        assertTrue(breaks.has("casinosound"));
    }
}
