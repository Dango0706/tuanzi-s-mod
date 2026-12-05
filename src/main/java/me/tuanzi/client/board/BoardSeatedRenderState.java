package me.tuanzi.client.board;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * 标记人形实体当前是否坐于棋盘专用座位 {@code BoardSeatEntity} 上，供盘腿姿势 Mixin 使用。
 */
@Environment(EnvType.CLIENT)
public interface BoardSeatedRenderState {
    boolean tuanzis_mod$isBoardSeated();

    void tuanzis_mod$setBoardSeated(boolean seated);
}
