package me.tuanzi.client.villager;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * 笼内村民渲染状态访问接口（通过 VillagerRenderState Mixin 注入）。
 */
@Environment(EnvType.CLIENT)
public interface CagedVillagerRenderStateAccess {
    boolean tuanzis_mod$isCaged();

    void tuanzis_mod$setCaged(boolean caged);

    @Nullable Identifier tuanzis_mod$getCompositeTexture();

    void tuanzis_mod$setCompositeTexture(@Nullable Identifier texture);
}
