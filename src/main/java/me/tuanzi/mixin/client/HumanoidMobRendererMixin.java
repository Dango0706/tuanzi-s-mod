package me.tuanzi.mixin.client;

import me.tuanzi.client.board.BoardSeatedRenderState;
import me.tuanzi.entity.BoardSeatEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(HumanoidMobRenderer.class)
public abstract class HumanoidMobRendererMixin {
    @Inject(method = "extractHumanoidRenderState", at = @At("TAIL"))
    private static void tuanzis_mod$markBoardSeatedState(
            LivingEntity entity,
            HumanoidRenderState state,
            float partialTicks,
            ItemModelResolver itemModelResolver,
            CallbackInfo ci
    ) {
        ((BoardSeatedRenderState) state).tuanzis_mod$setBoardSeated(entity.getVehicle() instanceof BoardSeatEntity);
    }
}
