package me.tuanzi.block.board;

import me.tuanzi.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * 国际象棋棋盘方块（3×3 多方块，支持双人 PVP 对弈与赌注）。
 */
public class WChessBlock extends AbstractBoardGameBlock {
    public static final VoxelShape AABB = Block.box(0, 0, 0, 16, 2, 16);

    public WChessBlock(Properties properties) {
        super(properties.mapColor(MapColor.WOOD).sound(BlockSoundSets.WOOD).strength(2.0F, 3.0F).forceSolidOn().noOcclusion());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART).isCenter() ? new WChessBlockEntity(pos, state) : null;
    }

    @Override
    protected <T extends BlockEntity> @Nullable BlockEntityTicker<T> createBoardTicker(BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlocks.WCHESS_BLOCK_ENTITY, AbstractBoardGameBlockEntity::serverTick);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return AABB;
    }
}
