package me.tuanzi.client.villager;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * 笼内村民实体客户端缓存状态访问接口（通过 Villager Mixin 注入）。
 */
@Environment(EnvType.CLIENT)
public interface CagedVillagerEntityAccess {
    boolean tuanzis_mod$isCagedInStation();
}
