package me.tuanzi;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import me.tuanzi.gacha.GachaLogic;
import me.tuanzi.gacha.GachaPool;
import me.tuanzi.gacha.GachaPoolItem;
import me.tuanzi.gacha.PlayerGachaManager;
import me.tuanzi.gacha.PlayerGachaState;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GachaAlwaysFateTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        PlayerGachaManager.setPersistenceEnabledForTest(false);
    }

    @AfterAll
    static void cleanup() {
        PlayerGachaManager.setPersistenceEnabledForTest(true);
    }

    private GachaPool createTestPool(String poolId) {
        GachaPool pool = new GachaPool(poolId, "测试卡池");
        for (String rarity : List.of("legendary", "epic", "rare", "uncommon", "common")) {
            List<GachaPoolItem> list = pool.getListByRarity(rarity);
            list.add(new GachaPoolItem(rarity + "_target", 10, List.of(), new ItemStack(Items.DIAMOND)));
            list.add(new GachaPoolItem(rarity + "_other", 10, List.of(), new ItemStack(Items.IRON_INGOT)));
        }
        return pool;
    }

    @Test
    @DisplayName("紫色及以下品质支持一直定轨，传说不支持")
    void testSupportsAlwaysTrackByRarity() {
        assertFalse(GachaLogic.supportsAlwaysTrack("legendary"));
        assertFalse(GachaLogic.supportsAlwaysTrack("LEGENDARY"));
        assertFalse(GachaLogic.supportsAlwaysTrack(null));
        assertTrue(GachaLogic.supportsAlwaysTrack("epic"));
        assertTrue(GachaLogic.supportsAlwaysTrack("rare"));
        assertTrue(GachaLogic.supportsAlwaysTrack("uncommon"));
        assertTrue(GachaLogic.supportsAlwaysTrack("common"));
    }

    @Test
    @DisplayName("setFateAnchor 对传说强制关闭 alwaysTrack，对紫色及以下保留设置")
    void testSetFateAnchorAlwaysTrackClamping() {
        PlayerGachaState state = new PlayerGachaState(UUID.randomUUID());

        state.setFateAnchor("normal", "legendary", "legendary_target", true);
        PlayerGachaState.FateAnchor legAnchor = state.getFateAnchor("normal", "legendary");
        assertNotNull(legAnchor);
        assertFalse(legAnchor.isAlwaysTrack(), "传说定轨不允许开启一直定轨");

        for (String rarity : List.of("epic", "rare", "uncommon", "common")) {
            state.setFateAnchor("normal", rarity, rarity + "_target", true);
            PlayerGachaState.FateAnchor anchor = state.getFateAnchor("normal", rarity);
            assertNotNull(anchor);
            assertTrue(anchor.isAlwaysTrack(), rarity + " 应支持开启一直定轨");
        }
    }

    @Test
    @DisplayName("单次定轨：紫色及以下与传说在自然命中或大保底命中后均重置定轨目标")
    void testSingleFateResetsOnHitForAllRarities() {
        GachaPool pool = createTestPool("normal");
        for (String rarity : List.of("legendary", "epic", "rare", "uncommon", "common")) {
            // 1. 命定值满大保底命中后重置
            PlayerGachaState state = new PlayerGachaState(UUID.randomUUID());
            String targetId = rarity + "_target";
            state.setFateAnchor("normal", rarity, targetId, false);
            int limit = GachaLogic.getFateLimit("normal", rarity);
            state.getFateAnchor("normal", rarity).setFateValue(limit);

            GachaPoolItem result = GachaLogic.resolveItemWithFate(null, state, pool, rarity, pool.getListByRarity(rarity), false);
            assertEquals(targetId, result.getId());
            assertNull(state.getFateAnchor("normal", rarity), rarity + " 单次定轨大保底命中后必须清除定轨目标");

            // 2. 自然抽中（池中仅剩目标物品时必中）后重置
            PlayerGachaState naturalState = new PlayerGachaState(UUID.randomUUID());
            naturalState.setFateAnchor("normal", rarity, targetId, false);
            List<GachaPoolItem> onlyTarget = List.of(pool.getItemById(targetId));

            GachaPoolItem naturalResult = GachaLogic.resolveItemWithFate(null, naturalState, pool, rarity, onlyTarget, false);
            assertEquals(targetId, naturalResult.getId());
            assertNull(naturalState.getFateAnchor("normal", rarity), rarity + " 单次定轨自然命中后必须清除定轨目标");
        }
    }

    @Test
    @DisplayName("一直定轨：紫色及以下抽出定轨物品后不重置定轨目标，仅清零命定值并可多轮保底")
    void testAlwaysTrackPreservesTargetAcrossMultipleCycles() {
        GachaPool pool = createTestPool("normal");
        for (String rarity : List.of("epic", "rare", "uncommon", "common")) {
            PlayerGachaState state = new PlayerGachaState(UUID.randomUUID());
            String targetId = rarity + "_target";
            String otherId = rarity + "_other";
            state.setFateAnchor("normal", rarity, targetId, true);

            List<GachaPoolItem> onlyOther = List.of(pool.getItemById(otherId));
            List<GachaPoolItem> onlyTarget = List.of(pool.getItemById(targetId));
            int limit = GachaLogic.getFateLimit("normal", rarity);

            // 第一轮：歪满 limit 次 -> 触发大保底命中
            for (int i = 0; i < limit; i++) {
                GachaPoolItem miss = GachaLogic.resolveItemWithFate(null, state, pool, rarity, onlyOther, false);
                assertEquals(otherId, miss.getId());
                assertEquals(i + 1, state.getFateAnchor("normal", rarity).getFateValue());
            }

            GachaPoolItem guarantee1 = GachaLogic.resolveItemWithFate(null, state, pool, rarity, onlyOther, false);
            assertEquals(targetId, guarantee1.getId(), rarity + " 命定值满后应必中定轨目标");
            PlayerGachaState.FateAnchor afterFirstHit = state.getFateAnchor("normal", rarity);
            assertNotNull(afterFirstHit, rarity + " 一直定轨在保底命中后不能清除定轨目标");
            assertEquals(targetId, afterFirstHit.getTargetItemId());
            assertTrue(afterFirstHit.isAlwaysTrack());
            assertEquals(0, afterFirstHit.getFateValue(), rarity + " 命中后命定值必须清零");

            // 第二轮：再歪满 limit 次 -> 再次保底命中，仍保留一直定轨
            for (int i = 0; i < limit; i++) {
                GachaPoolItem miss = GachaLogic.resolveItemWithFate(null, state, pool, rarity, onlyOther, false);
                assertEquals(otherId, miss.getId());
            }
            GachaPoolItem guarantee2 = GachaLogic.resolveItemWithFate(null, state, pool, rarity, onlyOther, false);
            assertEquals(targetId, guarantee2.getId());
            assertNotNull(state.getFateAnchor("normal", rarity));
            assertEquals(0, state.getFateAnchor("normal", rarity).getFateValue());
            assertTrue(state.getFateAnchor("normal", rarity).isAlwaysTrack());

            // 第三轮：自然命中 -> 同样保留一直定轨且命定值归零
            state.getFateAnchor("normal", rarity).setFateValue(1);
            GachaPoolItem naturalHit = GachaLogic.resolveItemWithFate(null, state, pool, rarity, onlyTarget, false);
            assertEquals(targetId, naturalHit.getId());
            assertNotNull(state.getFateAnchor("normal", rarity));
            assertEquals(targetId, state.getFateAnchor("normal", rarity).getTargetItemId());
            assertEquals(0, state.getFateAnchor("normal", rarity).getFateValue());
            assertTrue(state.getFateAnchor("normal", rarity).isAlwaysTrack());
        }
    }

    @Test
    @DisplayName("限定池紫色一直定轨与传说强制重置行为验证")
    void testLimitedPoolAlwaysTrackAndLegendaryReset() {
        GachaPool limitedPool = createTestPool("sakura_moon");
        PlayerGachaState state = new PlayerGachaState(UUID.randomUUID());

        // 史诗开启一直定轨（限定池 limit=1）
        state.setFateAnchor("sakura_moon", "epic", "epic_target", true);
        GachaPoolItem epicMiss = GachaLogic.resolveItemWithFate(null, state, limitedPool, "epic", List.of(limitedPool.getItemById("epic_other")), true);
        assertEquals("epic_other", epicMiss.getId());
        assertEquals(1, state.getFateAnchor("sakura_moon", "epic").getFateValue());

        GachaPoolItem epicHit = GachaLogic.resolveItemWithFate(null, state, limitedPool, "epic", List.of(limitedPool.getItemById("epic_other")), true);
        assertEquals("epic_target", epicHit.getId());
        assertNotNull(state.getFateAnchor("sakura_moon", "epic"));
        assertEquals(0, state.getFateAnchor("sakura_moon", "epic").getFateValue());
        assertTrue(state.getFateAnchor("sakura_moon", "epic").isAlwaysTrack());

        // 即使强行把传说 FateAnchor 的 alwaysTrack 设为 true（例如脏数据），抽出后仍必须重置
        state.setFateAnchor("sakura_moon", "legendary", "legendary_target", false);
        state.getFateAnchor("sakura_moon", "legendary").setAlwaysTrack(true);
        GachaPoolItem legHit = GachaLogic.resolveItemWithFate(null, state, limitedPool, "legendary", List.of(limitedPool.getItemById("legendary_target")), true);
        assertEquals("legendary_target", legHit.getId());
        assertNull(state.getFateAnchor("sakura_moon", "legendary"), "传说即使存在异常 alwaysTrack=true 标记也必须在抽出后重置");
    }

    @Test
    @DisplayName("Gson 旧存档反序列化兼容与新字段持久化验证")
    void testGsonBackwardCompatibilityAndRoundTrip() {
        Gson gson = new GsonBuilder().create();

        // 旧格式 JSON（无 alwaysTrack 字段）
        String legacyJson = """
                {
                  "uuid": "00000000-0000-0000-0000-000000000001",
                  "fateAnchors": {
                    "normal_epic": {
                      "targetItemId": "epic_target",
                      "fateValue": 1
                    }
                  }
                }
                """;
        PlayerGachaState legacyState = gson.fromJson(legacyJson, PlayerGachaState.class);
        PlayerGachaState.FateAnchor legacyAnchor = legacyState.getFateAnchor("normal", "epic");
        assertNotNull(legacyAnchor);
        assertEquals("epic_target", legacyAnchor.getTargetItemId());
        assertEquals(1, legacyAnchor.getFateValue());
        assertFalse(legacyAnchor.isAlwaysTrack(), "旧存档未包含 alwaysTrack 时必须默认为 false");

        // 新格式序列化往返
        PlayerGachaState newState = new PlayerGachaState(UUID.randomUUID());
        newState.setFateAnchor("normal", "epic", "epic_target", true);
        String serialized = gson.toJson(newState);
        PlayerGachaState deserialized = gson.fromJson(serialized, PlayerGachaState.class);
        assertTrue(deserialized.getFateAnchor("normal", "epic").isAlwaysTrack());
    }
}
