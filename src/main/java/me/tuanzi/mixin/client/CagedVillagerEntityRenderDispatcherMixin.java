package me.tuanzi.mixin.client;

import me.tuanzi.client.villager.CagedVillagerCompositeTextureCache;
import me.tuanzi.client.villager.CagedVillagerHelper;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 统一拦截笼内村民的渲染可见性判定（覆盖 Vanilla / Sodium / Iris Shadow Pass），
 * 并在资源重载时清理动态合成纹理缓存。
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class CagedVillagerEntityRenderDispatcherMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void tuanzis_mod$cullCagedVillager(
            E entity,
            Frustum culler,
            double camX,
            double camY,
            double camZ,
            float partialTicks,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (entity instanceof Villager villager && CagedVillagerHelper.isCagedVillager(villager)) {
            cir.setReturnValue(CagedVillagerHelper.shouldRenderCagedVillager(villager, culler, camX, camY, camZ));
        }
    }

    @Inject(method = "onResourceManagerReload", at = @At("HEAD"))
    private void tuanzis_mod$clearCagedVillagerTextureCache(ResourceManager resourceManager, CallbackInfo ci) {
        CagedVillagerCompositeTextureCache.clear();
    }
}
