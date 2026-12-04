package me.tuanzi.gametest;

import me.tuanzi.init.ModEnchantments;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * 钓鱼宝藏战利品与附魔池占比验证 GameTest
 */
public class FishingTreasureLootGameTest {

    private static void assertTrue(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(Component.literal(message));
        }
    }

    @GameTest
    public void testFishingTreasurePoolAndWeights(GameTestHelper helper) {
        var registryAccess = helper.getLevel().registryAccess();
        var enchRegistry = registryAccess.lookupOrThrow(Registries.ENCHANTMENT);

        Holder<Enchantment> satiation = enchRegistry.getOrThrow(ModEnchantments.SATIATION);
        Holder<Enchantment> dormantRepair = enchRegistry.getOrThrow(ModEnchantments.DORMANT_REPAIR);

        // 1. 标签归属校验
        assertTrue(helper, satiation.is(EnchantmentTags.ON_RANDOM_LOOT), "饱腹必须属于 ON_RANDOM_LOOT 标签");
        assertTrue(helper, dormantRepair.is(EnchantmentTags.ON_RANDOM_LOOT), "休眠修复必须属于 ON_RANDOM_LOOT 标签");
        assertTrue(helper, satiation.is(EnchantmentTags.TREASURE), "饱腹必须属于 TREASURE 标签");
        assertTrue(helper, dormantRepair.is(EnchantmentTags.TREASURE), "休眠修复必须属于 TREASURE 标签");
        assertTrue(helper, !satiation.is(EnchantmentTags.IN_ENCHANTING_TABLE), "饱腹不应进入附魔台池");
        assertTrue(helper, !dormantRepair.is(EnchantmentTags.IN_ENCHANTING_TABLE), "休眠修复不应进入附魔台池");
        assertTrue(helper, !dormantRepair.is(EnchantmentTags.TRADEABLE), "休眠修复不应进入交易池");

        // 2. 无独立池多掉落校验 & 占比恢复校验
        LootTable treasureTable = helper.getLevel().getServer().reloadableRegistries()
                .getLootTable(BuiltInLootTables.FISHING_TREASURE);
        LootParams params = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(net.minecraft.core.BlockPos.ZERO)))
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
                .create(LootContextParamSets.FISHING);

        final int totalRolls = 3600;
        int totalBooks = 0;
        int satiationOrDormantBooks = 0;

        for (int i = 0; i < totalRolls; i++) {
            List<ItemStack> items = treasureTable.getRandomItems(params);
            assertTrue(helper, items.size() == 1,
                    "钓鱼宝藏每次抽取应严格产出 1 件物品（不应有独立池多掉落），第 " + i + " 次产出数量: " + items.size());
            ItemStack stack = items.getFirst();
            if (stack.is(Items.ENCHANTED_BOOK)) {
                totalBooks++;
                ItemEnchantments stored = EnchantmentHelper.getEnchantmentsForCrafting(stack);
                if (stored.getLevel(satiation) > 0 || stored.getLevel(dormantRepair) > 0) {
                    satiationOrDormantBooks++;
                }
            }
        }

        double bookRatio = (double) totalBooks / totalRolls;
        assertTrue(helper, bookRatio >= 0.12 && bookRatio <= 0.22,
                String.format("钓鱼宝藏中附魔书占比应恢复至原版约 16.67%% ([0.12, 0.22])，实际: %.4f (%d/%d)",
                        bookRatio, totalBooks, totalRolls));

        double specialBookShare = totalBooks > 0 ? (double) satiationOrDormantBooks / totalBooks : 0.0;
        assertTrue(helper, specialBookShare < 0.15,
                String.format("饱腹与休眠修复合计占钓鱼附魔书比例应 < 15%%，实际: %.4f (%d/%d)",
                        specialBookShare, satiationOrDormantBooks, totalBooks));

        // 3. 原版 30 级钓鱼附魔书可抽中校验
        Optional<HolderSet.Named<Enchantment>> onRandomLootTag = enchRegistry.get(EnchantmentTags.ON_RANDOM_LOOT);
        assertTrue(helper, onRandomLootTag.isPresent(), "ON_RANDOM_LOOT 标签必须存在");

        RandomSource random = helper.getLevel().getRandom();
        boolean sawSatiation = false;
        boolean sawDormantRepair = false;

        for (int i = 0; i < 5000; i++) {
            ItemStack enchantedBook = EnchantmentHelper.enchantItem(
                    random, new ItemStack(Items.BOOK), 30, registryAccess, onRandomLootTag);
            ItemEnchantments stored = EnchantmentHelper.getEnchantmentsForCrafting(enchantedBook);
            int satLevel = stored.getLevel(satiation);
            if (satLevel > 0) {
                assertTrue(helper, satLevel >= 1 && satLevel <= 3, "饱腹等级应在 I-III 范围内，实际: " + satLevel);
                sawSatiation = true;
            }
            int dorLevel = stored.getLevel(dormantRepair);
            if (dorLevel > 0) {
                assertTrue(helper, dorLevel >= 1 && dorLevel <= 3, "休眠修复等级应在 I-III 范围内，实际: " + dorLevel);
                sawDormantRepair = true;
            }
            if (sawSatiation && sawDormantRepair) {
                break;
            }
        }

        assertTrue(helper, sawSatiation, "5000 次 30 级随机附魔抽样中应能抽中【饱腹】");
        assertTrue(helper, sawDormantRepair, "5000 次 30 级随机附魔抽样中应能抽中【休眠修复】");

        helper.succeed();
    }
}
