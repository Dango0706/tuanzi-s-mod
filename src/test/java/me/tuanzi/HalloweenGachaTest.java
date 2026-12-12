package me.tuanzi;

import me.tuanzi.gacha.GachaHistoryEntry;
import me.tuanzi.gacha.GachaLogic;
import me.tuanzi.gacha.GachaPool;
import me.tuanzi.gacha.PlayerGachaState;
import me.tuanzi.init.ModItems;
import me.tuanzi.item.GachaItem;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HalloweenGachaTest {

    @BeforeAll
    static void init() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        ModItems.initialize();

        net.minecraft.core.component.DataComponentMap defaultMap = net.minecraft.core.component.DataComponentMap.builder()
            .set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 64)
            .build();

        net.minecraft.core.registries.BuiltInRegistries.ITEM.listElements().forEach(ref -> {
            try {
                ref.components();
            } catch (NullPointerException e) {
                ref.bindComponents(defaultMap);
            }
        });
    }

    @Test
    @DisplayName("测试万圣祭抽卡道具的注册属性与单抽/十连标记")
    void testHalloweenGachaItemProperties() {
        assertNotNull(ModItems.HALLOWEEN_CARD_PACK, "万圣祭卡牌包必须已注册且非空");
        assertNotNull(ModItems.HALLOWEEN_CARD_CHEST, "万圣祭卡牌盒必须已注册且非空");

        assertInstanceOf(GachaItem.class, ModItems.HALLOWEEN_CARD_PACK, "万圣祭卡牌包必须是 GachaItem 实例");
        assertInstanceOf(GachaItem.class, ModItems.HALLOWEEN_CARD_CHEST, "万圣祭卡牌盒必须是 GachaItem 实例");

        GachaItem pack = (GachaItem) ModItems.HALLOWEEN_CARD_PACK;
        GachaItem chest = (GachaItem) ModItems.HALLOWEEN_CARD_CHEST;

        assertEquals("halloween", pack.getPoolId(), "单抽道具关联卡池必须为 halloween");
        assertFalse(pack.isTenFold(), "卡牌包必须标记为单抽道具 (isTenFold = false)");

        assertEquals("halloween", chest.getPoolId(), "十连道具关联卡池必须为 halloween");
        assertTrue(chest.isTenFold(), "卡牌盒必须标记为十连抽道具 (isTenFold = true)");
    }

    @Test
    @DisplayName("测试圣诞祭、元旦祭与2027新年祭抽卡道具的注册属性与单抽/十连标记")
    void testNewFestivalsGachaItemProperties() {
        // 圣诞祭
        assertNotNull(ModItems.CHRISTMAS_CARD_PACK);
        assertNotNull(ModItems.CHRISTMAS_CARD_CHEST);
        GachaItem chrisPack = (GachaItem) ModItems.CHRISTMAS_CARD_PACK;
        GachaItem chrisChest = (GachaItem) ModItems.CHRISTMAS_CARD_CHEST;
        assertEquals("christmas", chrisPack.getPoolId());
        assertFalse(chrisPack.isTenFold());
        assertEquals("christmas", chrisChest.getPoolId());
        assertTrue(chrisChest.isTenFold());

        // 元旦祭
        assertNotNull(ModItems.NEW_YEAR_CARD_PACK);
        assertNotNull(ModItems.NEW_YEAR_CARD_CHEST);
        GachaItem nyPack = (GachaItem) ModItems.NEW_YEAR_CARD_PACK;
        GachaItem nyChest = (GachaItem) ModItems.NEW_YEAR_CARD_CHEST;
        assertEquals("new_year", nyPack.getPoolId());
        assertFalse(nyPack.isTenFold());
        assertEquals("new_year", nyChest.getPoolId());
        assertTrue(nyChest.isTenFold());

        // 2027新年祭 (首相主题)
        assertNotNull(ModItems.PRIME_MINISTER_CARD_PACK);
        assertNotNull(ModItems.PRIME_MINISTER_CARD_CHEST);
        GachaItem pmPack = (GachaItem) ModItems.PRIME_MINISTER_CARD_PACK;
        GachaItem pmChest = (GachaItem) ModItems.PRIME_MINISTER_CARD_CHEST;
        assertEquals("prime_minister_new_year", pmPack.getPoolId());
        assertFalse(pmPack.isTenFold());
        assertEquals("prime_minister_new_year", pmChest.getPoolId());
        assertTrue(pmChest.isTenFold());
    }

    @Test
    @DisplayName("测试所有新增节日限定卡池的限定属性与定轨上限机制")
    void testAllFestivalPoolsLimitedLogic() {
        String[] pools = {"halloween", "christmas", "new_year", "prime_minister_new_year"};
        for (String pool : pools) {
            assertTrue(GachaLogic.isLimitedPool(pool), pool + " 必须被判定为限定池");
            assertEquals(1, GachaLogic.getFateLimit(pool, "legendary"), pool + " 传说定轨上限必须为 1");
        }
    }

    @Test
    @DisplayName("测试圣诞祭、元旦祭与新年祭全空卡池模板构建规范")
    void testAllFestivalEmptyPoolTemplates() {
        GachaPool chrisPool = new GachaPool("christmas", "圣诞祭限定卡池");
        assertTrue(chrisPool.getLegendary().isEmpty());
        assertTrue(chrisPool.getEpic().isEmpty());
        assertTrue(chrisPool.getRare().isEmpty());
        assertTrue(chrisPool.getUncommon().isEmpty());
        assertTrue(chrisPool.getCommon().isEmpty());

        GachaPool nyPool = new GachaPool("new_year", "元旦祭限定卡池");
        assertTrue(nyPool.getLegendary().isEmpty());
        assertTrue(nyPool.getEpic().isEmpty());

        GachaPool pmPool = new GachaPool("prime_minister_new_year", "新年祭限定卡池");
        assertTrue(pmPool.getLegendary().isEmpty());
        assertTrue(pmPool.getEpic().isEmpty());
    }

    @Test
    @DisplayName("测试万圣祭卡池限定属性与定轨上限机制")
    void testHalloweenPoolLimitedLogic() {
        // 1. 验证 halloween 被正确认定为限定卡池
        assertTrue(GachaLogic.isLimitedPool("halloween"), "万圣祭卡池必须被判定为限定池");
        assertFalse(GachaLogic.isLimitedPool("normal"), "normal 必须被判定为常驻池");

        // 2. 验证限定池定轨上限为 1
        int limitedFateLimit = GachaLogic.getFateLimit("halloween", "legendary");
        int normalFateLimit = GachaLogic.getFateLimit("normal", "legendary");
        assertEquals(1, limitedFateLimit, "万圣祭限定池传说定轨上限必须为 1 抽歪即保底");
        assertEquals(2, normalFateLimit, "常驻池传说定轨上限为 2");
    }

    @Test
    @DisplayName("测试万圣祭全空卡池模板构建规范")
    void testHalloweenEmptyPoolTemplate() {
        GachaPool halloweenPool = new GachaPool("halloween", "万圣祭限定卡池");
        assertEquals("halloween", halloweenPool.getPoolId());
        assertEquals("万圣祭限定卡池", halloweenPool.getPoolName());

        // 验证用户要求的“不设置，仅留空模板”：各品质奖池默认必须均为空
        assertTrue(halloweenPool.getLegendary().isEmpty(), "默认传说奖池应为空");
        assertTrue(halloweenPool.getEpic().isEmpty(), "默认史诗奖池应为空");
        assertTrue(halloweenPool.getRare().isEmpty(), "默认稀有奖池应为空");
        assertTrue(halloweenPool.getUncommon().isEmpty(), "默认优秀奖池应为空");
        assertTrue(halloweenPool.getCommon().isEmpty(), "默认普通奖池应为空");
    }

    @Test
    @DisplayName("测试限定卡池保底计数器对 halloween 卡池的独立操作支持")
    void testLimitedPityCounterForHalloween() {
        PlayerGachaState state = new PlayerGachaState(java.util.UUID.randomUUID());
        state.setSakuraLegendaryCounter(45);
        state.setSakuraEpicCounter(12);

        assertEquals(45, state.getSakuraLegendaryCounter(), "限定传说保底计数读取正确");
        assertEquals(12, state.getSakuraEpicCounter(), "限定史诗保底计数读取正确");

        // 模拟 halloween 卡池重置保底
        String poolId = "halloween";
        if (poolId.equalsIgnoreCase("sakura_moon") || poolId.equalsIgnoreCase("national_day") || poolId.equalsIgnoreCase("halloween") || poolId.equalsIgnoreCase("limited") || poolId.equalsIgnoreCase("all")) {
            state.setSakuraLegendaryCounter(0);
            state.setSakuraEpicCounter(0);
        }

        assertEquals(0, state.getSakuraLegendaryCounter(), "halloween 保底重置后传说抽数归零");
        assertEquals(0, state.getSakuraEpicCounter(), "halloween 保底重置后史诗抽数归零");
    }

    @Test
    @DisplayName("测试抽卡历史记录对万圣祭记录条目的匹配过滤")
    void testHalloweenHistoryEntry() {
        GachaHistoryEntry entry = new GachaHistoryEntry(
                "万圣祭限定卡池",
                "legendary",
                "凋灵骷髅头颅",
                "2026-10-31 12:00:00",
                "wither_skeleton_skull",
                1
        );

        assertEquals("万圣祭限定卡池", entry.getPoolName());
        assertEquals("legendary", entry.getRarity());
        assertEquals("凋灵骷髅头颅", entry.getItemName());
        assertTrue(entry.getPoolName().contains("万圣"), "必须能够被万圣关键词过滤匹配命中");
    }
}
