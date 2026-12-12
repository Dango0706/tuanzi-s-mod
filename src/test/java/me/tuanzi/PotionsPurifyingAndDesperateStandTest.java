package me.tuanzi;

import me.tuanzi.client.gui.TraumaHud;
import me.tuanzi.config.ModConfig;
import me.tuanzi.effect.PurifyingPulseStatusEffect;
import me.tuanzi.init.ModPotions;
import me.tuanzi.init.ModStatusEffects;
import me.tuanzi.util.DesperateStandHelper;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PotionsPurifyingAndDesperateStandTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ModStatusEffects.initialize();
        ModPotions.initialize();
    }

    @Test
    @DisplayName("创伤值数字格式化：整数不显示.0，小数保留1位")
    void testFormatTraumaValue() {
        assertEquals("0", DesperateStandHelper.formatTraumaValue(0.0f));
        assertEquals("0", DesperateStandHelper.formatTraumaValue(-3.2f));
        assertEquals("37", DesperateStandHelper.formatTraumaValue(37.0f));
        assertEquals("37", DesperateStandHelper.formatTraumaValue(37.04f));
        assertEquals("12.3", DesperateStandHelper.formatTraumaValue(12.34f));
        assertEquals("5.5", DesperateStandHelper.formatTraumaValue(5.5f));
        assertEquals("18", DesperateStandHelper.formatTraumaValue(17.99f));
    }

    @Test
    @DisplayName("击杀敌对生物按最大生命值 10% 消减创伤值并下限钳制为 0")
    void testKillTraumaReduction() {
        assertEquals(2.0f, DesperateStandHelper.calcKillTraumaReduction(20.0f), 1e-5f);
        assertEquals(4.0f, DesperateStandHelper.calcKillTraumaReduction(40.0f), 1e-5f);
        assertEquals(40.0f, DesperateStandHelper.calcKillTraumaReduction(400.0f), 1e-5f);
        assertEquals(0.0f, DesperateStandHelper.calcKillTraumaReduction(0.0f), 1e-5f);

        assertEquals(15.0f, DesperateStandHelper.applyKillReduction(17.0f, 20.0f), 1e-5f);
        assertEquals(0.0f, DesperateStandHelper.applyKillReduction(1.5f, 20.0f), 1e-5f);
    }

    @Test
    @DisplayName("净化脉冲：牛奶可清除负面判定与持续时间 -50% 公式")
    void testPurifyingPulseFilteringAndDurationHalving() {
        assertTrue(PurifyingPulseStatusEffect.isMilkClearableHarmful(MobEffects.POISON));
        assertTrue(PurifyingPulseStatusEffect.isMilkClearableHarmful(MobEffects.WEAKNESS));
        assertTrue(PurifyingPulseStatusEffect.isMilkClearableHarmful(MobEffects.SLOWNESS));

        assertFalse(PurifyingPulseStatusEffect.isMilkClearableHarmful(MobEffects.STRENGTH));
        assertFalse(PurifyingPulseStatusEffect.isMilkClearableHarmful(MobEffects.GLOWING));
        assertFalse(PurifyingPulseStatusEffect.isMilkClearableHarmful(ModStatusEffects.ADRENALINE_OVERDRAW));
        assertFalse(PurifyingPulseStatusEffect.isMilkClearableHarmful(ModStatusEffects.PURIFYING_PULSE));
        assertFalse(PurifyingPulseStatusEffect.isMilkClearableHarmful(ModStatusEffects.DESPERATE_STAND));

        assertEquals(100, PurifyingPulseStatusEffect.halveDuration(200));
        assertEquals(8, PurifyingPulseStatusEffect.halveDuration(15));
        assertEquals(1, PurifyingPulseStatusEffect.halveDuration(1));
        assertEquals(MobEffectInstance.INFINITE_DURATION, PurifyingPulseStatusEffect.halveDuration(MobEffectInstance.INFINITE_DURATION));
    }

    @Test
    @DisplayName("药水注册：净化药水(45s/90s)与背水药水(30s无延长)持续时间校验")
    void testPotionRegistrations() {
        List<MobEffectInstance> purifying = ModPotions.PURIFYING_POTION.value().getEffects();
        assertEquals(1, purifying.size());
        assertEquals(ModStatusEffects.PURIFYING_PULSE, purifying.getFirst().getEffect());
        assertEquals(900, purifying.getFirst().getDuration());

        List<MobEffectInstance> longPurifying = ModPotions.LONG_PURIFYING_POTION.value().getEffects();
        assertEquals(1, longPurifying.size());
        assertEquals(ModStatusEffects.PURIFYING_PULSE, longPurifying.getFirst().getEffect());
        assertEquals(1800, longPurifying.getFirst().getDuration());

        List<MobEffectInstance> desperate = ModPotions.DESPERATE_STAND_POTION.value().getEffects();
        assertEquals(1, desperate.size());
        assertEquals(ModStatusEffects.DESPERATE_STAND, desperate.getFirst().getEffect());
        assertEquals(600, desperate.getFirst().getDuration());
    }

    @Test
    @DisplayName("创伤条 HUD 定位与冲突避让计算（生命条上方2px / 冲突上方2px / 屏幕右侧中部）")
    void testTraumaHudLayoutAndConflictResolution() {
        int sw = 427;
        int sh = 240;
        int vanillaTopY = sh - 39; // 201

        // 1. 无冲突：严格位于生命条正上方 2px (y = 201 - 2 - 9 = 190)，左对齐 xLeft = sw/2 - 91
        TraumaHud.HudPosition noConflict = TraumaHud.computePosition(
                sw, sh, vanillaTopY, 55,
                false, sw / 2 - 64, sh - 58, sw / 2 + 64, sh - 42,
                ModConfig.TraumaHudConflictMode.ABOVE_CONFLICT
        );
        assertFalse(noConflict.conflictDetected());
        assertEquals(sw / 2 - 91, noConflict.barX());
        assertEquals(vanillaTopY - 11, noConflict.barY());

        // 2. 与过热条冲突且配置为 ABOVE_CONFLICT：置于冲突 HUD 上方 2px
        int cinderTop = sh - 58; // 182
        TraumaHud.HudPosition aboveConflict = TraumaHud.computePosition(
                sw, sh, vanillaTopY, 55,
                true, sw / 2 - 64, cinderTop, sw / 2 + 64, sh - 42,
                ModConfig.TraumaHudConflictMode.ABOVE_CONFLICT
        );
        assertTrue(aboveConflict.conflictDetected());
        assertEquals(sw / 2 - 91, aboveConflict.barX());
        assertEquals(cinderTop - 2 - TraumaHud.HEART_SIZE, aboveConflict.barY());

        // 3. 与过热条冲突且配置为 RIGHT_CENTER：切换至屏幕右侧中部
        TraumaHud.HudPosition rightCenter = TraumaHud.computePosition(
                sw, sh, vanillaTopY, 55,
                true, sw / 2 - 64, cinderTop, sw / 2 + 64, sh - 42,
                ModConfig.TraumaHudConflictMode.RIGHT_CENTER
        );
        assertTrue(rightCenter.conflictDetected());
        assertEquals(sw - (TraumaHud.HEART_BAR_WIDTH + TraumaHud.TEXT_GAP + 55) - 6, rightCenter.barX());
        assertEquals(sh / 2 - TraumaHud.HEART_SIZE / 2, rightCenter.barY());
    }

    @Test
    @DisplayName("ModConfig 新增 traumaHudConflictMode 读写持久化与缺省回退")
    void testModConfigTraumaHudMode(@TempDir Path tempDir) throws IOException {
        Path configPath = tempDir.resolve("config.json");
        ModConfig.load(configPath);
        assertEquals(ModConfig.TraumaHudConflictMode.ABOVE_CONFLICT, ModConfig.getTraumaHudConflictMode());

        ModConfig.setTraumaHudConflictMode(ModConfig.TraumaHudConflictMode.RIGHT_CENTER, configPath);
        assertEquals(ModConfig.TraumaHudConflictMode.RIGHT_CENTER, ModConfig.getTraumaHudConflictMode());

        ModConfig.setTraumaHudConflictMode(ModConfig.TraumaHudConflictMode.ABOVE_CONFLICT, tempDir.resolve("other.json"));
        ModConfig.load(configPath);
        assertEquals(ModConfig.TraumaHudConflictMode.RIGHT_CENTER, ModConfig.getTraumaHudConflictMode());

        // 兼容旧配置（仅含 enableCasinoRecipes）自动补全默认 ABOVE_CONFLICT
        Path legacyPath = tempDir.resolve("legacy.json");
        Files.writeString(legacyPath, "{\"enableCasinoRecipes\":false}", StandardCharsets.UTF_8);
        ModConfig.load(legacyPath);
        assertEquals(ModConfig.TraumaHudConflictMode.ABOVE_CONFLICT, ModConfig.getTraumaHudConflictMode());
        assertFalse(ModConfig.isCasinoRecipesEnabled());
    }
}
