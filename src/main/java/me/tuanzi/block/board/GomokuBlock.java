package me.tuanzi.block.board;

import me.tuanzi.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * 五子棋棋盘方块（3×3 多方块，支持双人 PVP 对弈与赌注）。
 */
public class GomokuBlock extends AbstractBoardGameBlock {

    public static final VoxelShape LEFT_UP = Block.box(8, 0, 8, 16, 2, 16);
    public static final VoxelShape LEFT_UP_WITH_BOX = Shapes.or(LEFT_UP, Block.box(11, 0, 2, 16, 4, 7));
    public static final VoxelShape UP = Block.box(0, 0, 8, 16, 2, 16);
    public static final VoxelShape RIGHT_UP = Block.box(0, 0, 8, 8, 2, 16);
    public static final VoxelShape RIGHT_UP_WITH_BOX = Shapes.or(RIGHT_UP, Block.box(9, 0, 11, 14, 4, 16));
    public static final VoxelShape LEFT_CENTER = Block.box(8, 0, 0, 16, 2, 16);
    public static final VoxelShape CENTER = Block.box(0, 0, 0, 16, 2, 16);
    public static final VoxelShape RIGHT_CENTER = Block.box(0, 0, 0, 8, 2, 16);
    public static final VoxelShape LEFT_DOWN = Block.box(8, 0, 0, 16, 2, 8);
    public static final VoxelShape LEFT_DOWN_WITH_BOX = Shapes.or(LEFT_DOWN, Block.box(2, 0, 0, 7, 4, 5));
    public static final VoxelShape DOWN = Block.box(0, 0, 0, 16, 2, 8);
    public static final VoxelShape RIGHT_DOWN = Block.box(0, 0, 0, 8, 2, 8);
    public static final VoxelShape RIGHT_DOWN_WITH_BOX = Shapes.or(RIGHT_DOWN, Block.box(0, 0, 9, 5, 4, 14));

    public GomokuBlock(Properties properties) {
        super(properties.mapColor(MapColor.WOOD).sound(BlockSoundSets.WOOD).strength(2.0F, 3.0F).forceSolidOn().noOcclusion());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART).isCenter() ? new GomokuBlockEntity(pos, state) : null;
    }

    @Override
    protected <T extends BlockEntity> @Nullable BlockEntityTicker<T> createBoardTicker(BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlocks.GOMOKU_BLOCK_ENTITY, AbstractBoardGameBlockEntity::serverTick);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(PART)) {
            case LEFT_UP -> state.getValue(FACING).getAxis() == Direction.Axis.X ? LEFT_UP_WITH_BOX : LEFT_UP;
            case UP -> UP;
            case RIGHT_UP -> state.getValue(FACING).getAxis() == Direction.Axis.Z ? RIGHT_UP_WITH_BOX : RIGHT_UP;
            case LEFT_CENTER -> LEFT_CENTER;
            case RIGHT_CENTER -> RIGHT_CENTER;
            case LEFT_DOWN -> state.getValue(FACING).getAxis() == Direction.Axis.Z ? LEFT_DOWN_WITH_BOX : LEFT_DOWN;
            case DOWN -> DOWN;
            case RIGHT_DOWN -> state.getValue(FACING).getAxis() == Direction.Axis.X ? RIGHT_DOWN_WITH_BOX : RIGHT_DOWN;
            default -> CENTER;
        };
    }
}
