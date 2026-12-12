package me.tuanzi.block.entity;

import me.tuanzi.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class ColorBlockBlockEntity extends BlockEntity {
    private int color = 0xFFFFFF; // 默认白色

    public ColorBlockBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.COLOR_BLOCK_BLOCK_ENTITY, pos, state);
    }

    public int getColor() {
        return this.color;
    }

    public void setColor(int color) {
        me.tuanzi.util.ModLog.debug("[ColorBlockEntity] setColor on " + (this.level != null && this.level.isClientSide() ? "client" : "server") + ": " + String.format("#%06X", color));
        this.color = color;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        } else {
            // 暂时注释：等待 Voxy 更新至 Minecraft 26.4
            // me.tuanzi.integration.voxy.VoxyColorSupport.notifyClientColorChanged(this.level, this.worldPosition);
        }
    }

    /**
     * 仅供客户端离屏蓝图预览使用：直接写入颜色，不触发世界同步与高频日志。
     */
    public void setPreviewColor(int color) {
        this.color = color;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int oldColor = this.color;
        this.color = input.getIntOr("Color", 0xFFFFFF);
        me.tuanzi.util.ModLog.debug("[ColorBlockEntity] loadAdditional, loaded color: " + String.format("#%06X", this.color));
        if (this.color != oldColor && this.level != null && this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
            // 暂时注释：等待 Voxy 更新至 Minecraft 26.4
            // me.tuanzi.integration.voxy.VoxyColorSupport.notifyClientColorChanged(this.level, this.worldPosition);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Color", this.color);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Color", this.color);
        return tag;
    }
}
