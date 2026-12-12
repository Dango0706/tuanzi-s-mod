package me.tuanzi.mixin.client;

import me.tuanzi.client.villager.CagedVillagerEntityAccess;
import me.tuanzi.client.villager.CagedVillagerHelper;
import me.tuanzi.init.ModBlocks;
import me.tuanzi.mixin.LivingEntityAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 笼内村民客户端身份缓存与稳态 Tick 短路 Mixin。
 */
@Mixin(Villager.class)
public abstract class CagedVillagerClientMixin implements CagedVillagerEntityAccess {

    @Unique
    private boolean tuanzis_mod$cagedCached = false;
    @Unique
    private long tuanzis_mod$lastCheckedPos = Long.MIN_VALUE;
    @Unique
    private int tuanzis_mod$lastCheckTick = Integer.MIN_VALUE;

    @Override
    public boolean tuanzis_mod$isCagedInStation() {
        Villager villager = (Villager) (Object) this;
        Level level = villager.level();
        if (level == null || !level.isClientSide() || !villager.isNoAi() || villager.getScale() > CagedVillagerHelper.MAX_CAGED_SCALE) {
            this.tuanzis_mod$cagedCached = false;
            return false;
        }
        BlockPos pos = villager.blockPosition();
        long packedPos = pos.asLong();
        int tick = villager.tickCount;
        if (packedPos != this.tuanzis_mod$lastCheckedPos
                || this.tuanzis_mod$lastCheckTick == Integer.MIN_VALUE
                || (tick - this.tuanzis_mod$lastCheckTick) >= 20
                || tick < this.tuanzis_mod$lastCheckTick) {
            this.tuanzis_mod$lastCheckedPos = packedPos;
            this.tuanzis_mod$lastCheckTick = tick;
            this.tuanzis_mod$cagedCached = level.getBlockState(pos).is(ModBlocks.SOUL_MERCHANT_STATION);
        }
        return this.tuanzis_mod$cagedCached;
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void tuanzis_mod$shortCircuitSteadyCagedTick(CallbackInfo ci) {
        Villager villager = (Villager) (Object) this;
        Level level = villager.level();
        if (level == null || !level.isClientSide() || !this.tuanzis_mod$isCagedInStation()) {
            return;
        }
        if (villager.isInterpolating()
                || ((LivingEntityAccessor) villager).getTuanziLerpHeadSteps() > 0
                || villager.getUnhappyCounter() > 0
                || villager.hurtTime > 0
                || villager.deathTime > 0) {
            return;
        }
        villager.yBodyRotO = villager.yBodyRot;
        villager.yHeadRotO = villager.yHeadRot;
        ci.cancel();
    }
}
