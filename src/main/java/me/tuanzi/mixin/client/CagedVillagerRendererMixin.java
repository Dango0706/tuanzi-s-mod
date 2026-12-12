package me.tuanzi.mixin.client;

import me.tuanzi.client.villager.CagedVillagerCompositeTextureCache;
import me.tuanzi.client.villager.CagedVillagerHelper;
import me.tuanzi.client.villager.CagedVillagerRenderStateAccess;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 笼内村民状态提取增强：关闭实体脚底阴影、锁定静止姿态并注入单通道合成纹理。
 */
@Mixin(VillagerRenderer.class)
public abstract class CagedVillagerRendererMixin {

    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/npc/villager/Villager;Lnet/minecraft/client/renderer/entity/state/VillagerRenderState;F)V",
            at = @At("TAIL")
    )
    private void tuanzis_mod$extractCagedState(
            Villager entity,
            VillagerRenderState state,
            float partialTicks,
            CallbackInfo ci
    ) {
        if (!(state instanceof CagedVillagerRenderStateAccess access)) {
            return;
        }
        boolean caged = CagedVillagerHelper.isCagedVillager(entity);
        access.tuanzis_mod$setCaged(caged);
        if (!caged) {
            access.tuanzis_mod$setCompositeTexture(null);
            return;
        }
        state.walkAnimationSpeed = 0.0F;
        state.isUnhappy = false;
        if (state.wornHeadType == null && state.headItem.isEmpty() && state.heldItem.isEmpty()) {
            access.tuanzis_mod$setCompositeTexture(
                    CagedVillagerCompositeTextureCache.getOrCreate(state.villagerData, state.isBaby)
            );
        } else {
            access.tuanzis_mod$setCompositeTexture(null);
        }
    }

    @Inject(
            method = "getShadowRadius(Lnet/minecraft/client/renderer/entity/state/VillagerRenderState;)F",
            at = @At("HEAD"),
            cancellable = true
    )
    private void tuanzis_mod$disableCagedShadow(VillagerRenderState state, CallbackInfoReturnable<Float> cir) {
        if (state instanceof CagedVillagerRenderStateAccess access && access.tuanzis_mod$isCaged()) {
            cir.setReturnValue(0.0F);
        }
    }

    @Inject(
            method = "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/VillagerRenderState;)Lnet/minecraft/resources/Identifier;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void tuanzis_mod$useCompositeTexture(VillagerRenderState state, CallbackInfoReturnable<Identifier> cir) {
        if (state instanceof CagedVillagerRenderStateAccess access) {
            Identifier composite = access.tuanzis_mod$getCompositeTexture();
            if (composite != null) {
                cir.setReturnValue(composite);
            }
        }
    }
}
