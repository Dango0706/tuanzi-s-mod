package me.tuanzi.mixin.client;

import me.tuanzi.client.board.BoardSeatedRenderState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Environment(EnvType.CLIENT)
@Mixin(HumanoidRenderState.class)
public abstract class HumanoidRenderStateMixin implements BoardSeatedRenderState {
    @Unique
    private boolean tuanzis_mod$boardSeated;

    @Override
    public boolean tuanzis_mod$isBoardSeated() {
        return this.tuanzis_mod$boardSeated;
    }

    @Override
    public void tuanzis_mod$setBoardSeated(boolean seated) {
        this.tuanzis_mod$boardSeated = seated;
    }
}
