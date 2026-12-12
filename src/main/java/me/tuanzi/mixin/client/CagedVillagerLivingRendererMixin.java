package me.tuanzi.mixin.client;

import me.tuanzi.client.villager.CagedVillagerRenderStateAccess;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 当笼内村民已使用单通道合成纹理时，跳过额外渲染层（CustomHead / VillagerProfession / CrossedArms）。
 */
@Mixin(LivingEntityRenderer.class)
public abstract class CagedVillagerLivingRendererMixin {

    @Inject(method = "shouldRenderLayers", at = @At("HEAD"), cancellable = true)
    private <S extends LivingEntityRenderState> void tuanzis_mod$skipLayersWhenComposited(
            S state,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (state instanceof CagedVillagerRenderStateAccess access
                && access.tuanzis_mod$getCompositeTexture() != null) {
            cir.setReturnValue(false);
        }
    }
}
