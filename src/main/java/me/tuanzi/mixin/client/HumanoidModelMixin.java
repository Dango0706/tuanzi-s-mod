package me.tuanzi.mixin.client;

import me.tuanzi.client.board.BoardCrossLeggedPose;
import me.tuanzi.client.board.BoardSeatedRenderState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends HumanoidRenderState> {
    @Shadow
    public ModelPart leftLeg;
    @Shadow
    public ModelPart rightLeg;

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",
            at = @At("TAIL")
    )
    private void tuanzis_mod$applyBoardCrossLeggedPose(T state, CallbackInfo ci) {
        if (state.isPassenger && ((BoardSeatedRenderState) state).tuanzis_mod$isBoardSeated()) {
            BoardCrossLeggedPose.apply(this.leftLeg, this.rightLeg);
        }
    }
}
