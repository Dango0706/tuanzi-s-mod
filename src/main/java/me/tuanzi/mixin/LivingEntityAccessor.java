package me.tuanzi.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("lastHurtByPlayerMemoryTime")
    int getTuanziLastHurtByPlayerMemoryTime();

    @Accessor("lerpHeadSteps")
    int getTuanziLerpHeadSteps();
}
