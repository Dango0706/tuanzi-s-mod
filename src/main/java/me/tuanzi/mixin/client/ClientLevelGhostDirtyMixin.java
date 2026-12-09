package me.tuanzi.mixin.client;

import me.tuanzi.client.ClientGhostManager;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 监听客户端世界方块更新与区块加载事件，为蓝图虚影分块网格精确标脏。
 */
@Mixin(ClientLevel.class)
public class ClientLevelGhostDirtyMixin {

    @Inject(method = "sendBlockUpdated", at = @At("RETURN"))
    private void tuanzis_mod$onSendBlockUpdated(BlockPos pos, BlockState oldState, BlockState newState, int updateFlags, CallbackInfo ci) {
        if (ClientGhostManager.hasActiveGhost()) {
            ClientGhostManager.onWorldBlockChanged(pos);
        }
    }

    @Inject(method = "setBlocksDirty", at = @At("RETURN"))
    private void tuanzis_mod$onSetBlocksDirty(BlockPos pos, BlockState oldState, BlockState newState, CallbackInfo ci) {
        if (ClientGhostManager.hasActiveGhost()) {
            ClientGhostManager.onWorldBlockChanged(pos);
        }
    }

    @Inject(method = "onChunkLoaded", at = @At("RETURN"))
    private void tuanzis_mod$onChunkLoaded(ChunkPos pos, CallbackInfo ci) {
        if (ClientGhostManager.hasActiveGhost()) {
            ClientGhostManager.onWorldChunkLoaded(pos.x() << 4, pos.z() << 4);
        }
    }
}
