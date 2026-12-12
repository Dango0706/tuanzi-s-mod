package me.tuanzi;

import me.tuanzi.init.ModItems;
import me.tuanzi.item.RiftScarItem;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RiftScarTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ModItems.initialize();
    }

    @Test
    @DisplayName("验证裂虚之痕已正确注册且主手属性包含 0.25 横扫攻击比率及原有攻击力与攻速")
    void testRiftScarAttributeModifiers() {
        assertSame(ModItems.RIFT_SCAR,
                BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "rift_scar")),
                "裂虚之痕必须在物品注册表中以 tuanzis_mod:rift_scar 注册");

        ItemAttributeModifiers modifiers = RiftScarItem.createAttributes();
        assertNotNull(modifiers, "裂虚之痕属性修饰符不应为空");

        assertEquals(0.25, modifiers.compute(Attributes.SWEEPING_DAMAGE_RATIO, 0.0, EquipmentSlot.MAINHAND), 1e-6,
                "主手持握裂虚之痕时，横扫攻击比率加成应为 0.25");
        assertEquals(0.0, modifiers.compute(Attributes.SWEEPING_DAMAGE_RATIO, 0.0, EquipmentSlot.OFFHAND), 1e-6,
                "副手持握裂虚之痕时，不应生效主手横扫攻击比率加成");
        assertEquals(5.12, modifiers.compute(Attributes.ATTACK_DAMAGE, 1.0, EquipmentSlot.MAINHAND), 1e-6,
                "主手持握裂虚之痕时，总基础攻击力应保持为 5.12");
        assertEquals(2.0, modifiers.compute(Attributes.ATTACK_SPEED, 4.0, EquipmentSlot.MAINHAND), 1e-6,
                "主手持握裂虚之痕时，总攻击速度应保持为 2.0");

        boolean hasSweepingEntry = modifiers.modifiers().stream().anyMatch(entry ->
                entry.attribute().is(Attributes.SWEEPING_DAMAGE_RATIO)
                        && entry.slot() == EquipmentSlotGroup.MAINHAND
                        && entry.modifier().id().equals(Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "rift_scar_sweeping_damage_ratio"))
                        && entry.modifier().operation() == AttributeModifier.Operation.ADD_VALUE
                        && Math.abs(entry.modifier().amount() - 0.25) < 1e-6
        );
        assertTrue(hasSweepingEntry, "必须显式注册 ID 为 tuanzis_mod:rift_scar_sweeping_damage_ratio 的主手 +0.25 横扫攻击比率修饰符");

        boolean hasBaseDamageEntry = modifiers.modifiers().stream().anyMatch(entry ->
                entry.attribute().is(Attributes.ATTACK_DAMAGE)
                        && entry.modifier().id().equals(Item.BASE_ATTACK_DAMAGE_ID)
        );
        assertTrue(hasBaseDamageEntry, "必须保留原版 BASE_ATTACK_DAMAGE_ID 攻击力修饰符");
    }
}
