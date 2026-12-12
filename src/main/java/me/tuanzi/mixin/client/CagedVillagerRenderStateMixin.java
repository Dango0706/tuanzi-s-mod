package me.tuanzi.mixin.client;

import me.tuanzi.client.villager.CagedVillagerRenderStateAccess;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * 为 {@link VillagerRenderState} 附加笼内标记与单通道合成纹理缓存字段。
 */
@Mixin(VillagerRenderState.class)
public abstract class CagedVillagerRenderStateMixin implements CagedVillagerRenderStateAccess {

    @Unique
    private boolean tuanzis_mod$caged = false;

    @Unique
    private @Nullable Identifier tuanzis_mod$compositeTexture = null;

    @Override
    public boolean tuanzis_mod$isCaged() {
        return this.tuanzis_mod$caged;
    }

    @Override
    public void tuanzis_mod$setCaged(boolean caged) {
        this.tuanzis_mod$caged = caged;
    }

    @Override
    public @Nullable Identifier tuanzis_mod$getCompositeTexture() {
        return this.tuanzis_mod$compositeTexture;
    }

    @Override
    public void tuanzis_mod$setCompositeTexture(@Nullable Identifier texture) {
        this.tuanzis_mod$compositeTexture = texture;
    }
}
