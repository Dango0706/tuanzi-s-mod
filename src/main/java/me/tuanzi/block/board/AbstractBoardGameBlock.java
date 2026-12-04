package me.tuanzi.block.board;

import me.tuanzi.game.board.BoardGamePhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * 3×3 多方块棋盘公共基类：
 * 处理多方块放置与整体拆除、对局期间破坏保护、赌注返还以及空手交互委托。
 */
public abstract class AbstractBoardGameBlock extends BaseEntityBlock {
    public static final EnumProperty<BoardPart> PART = EnumProperty.create("part", BoardPart.class);
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

    private static final ThreadLocal<Boolean> REMOVING_BOARD = ThreadLocal.withInitial(() -> false);

    protected AbstractBoardGameBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(PART, BoardPart.CENTER)
                .setValue(FACING, Direction.NORTH));
    }

    public static BlockPos getCenterPos(BlockPos pos, BlockState state) {
        if (!state.hasProperty(PART)) {
            return pos;
        }
        BoardPart part = state.getValue(PART);
        return pos.subtract(new Vec3i(part.getPosX(), 0, part.getPosY()));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, FACING);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos centerPos = context.getClickedPos();
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                BlockPos searchPos = centerPos.offset(i, 0, j);
                if (!context.getLevel().getBlockState(searchPos).canBeReplaced(context)) {
                    return null;
                }
            }
        }
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) {
            return;
        }
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                BoardPart part = BoardPart.getPartByPos(i, j);
                if (part != null && !part.isCenter()) {
                    level.setBlock(pos.offset(i, 0, j), state.setValue(PART, part), Block.UPDATE_ALL);
                }
            }
        }
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (!player.isCreative()) {
            BlockPos centerPos = getCenterPos(pos, state);
            if (level.getBlockEntity(centerPos) instanceof AbstractBoardGameBlockEntity boardBe
                    && boardBe.getPhase() == BoardGamePhase.PLAYING) {
                return 0.0F;
            }
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel serverLevel && !REMOVING_BOARD.get()) {
            BlockPos centerPos = getCenterPos(pos, state);
            if (!player.isCreative()
                    && serverLevel.getBlockEntity(centerPos) instanceof AbstractBoardGameBlockEntity boardBe
                    && boardBe.getPhase() == BoardGamePhase.PLAYING) {
                // 对局期间仅允许创造模式破坏，普通玩家不会触达此处（受 PlayerBlockBreakEvents.BEFORE 拦截）
                return state;
            }
            removeWholeBoard(serverLevel, centerPos, !player.isCreative(), null);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion,
                                  BiConsumer<ItemStack, BlockPos> onHit) {
        if (!state.isAir() && explosion.getBlockInteraction() != Explosion.BlockInteraction.TRIGGER_BLOCK) {
            BlockPos centerPos = getCenterPos(pos, state);
            if (level.getBlockEntity(centerPos) instanceof AbstractBoardGameBlockEntity boardBe
                    && boardBe.getPhase() == BoardGamePhase.PLAYING) {
                // 对局进行中同样保护棋盘不被意外炸毁，以免破坏对局与赌注环境
                return;
            }
            if (!REMOVING_BOARD.get()) {
                boolean dropItem = this.dropFromExplosion(explosion);
                removeWholeBoard(level, centerPos, dropItem, onHit);
                this.wasExploded(level, pos, explosion);
            }
        }
    }

    private void removeWholeBoard(ServerLevel level, BlockPos centerPos, boolean dropBoardItem,
                                  @Nullable BiConsumer<ItemStack, BlockPos> explosionDropConsumer) {
        REMOVING_BOARD.set(true);
        try {
            if (level.getBlockEntity(centerPos) instanceof AbstractBoardGameBlockEntity boardBe) {
                boardBe.refundAllWagersAndClearSeats();
            }
            if (dropBoardItem) {
                ItemStack drop = new ItemStack(this);
                if (explosionDropConsumer != null) {
                    explosionDropConsumer.accept(drop, centerPos);
                } else {
                    popResource(level, centerPos, drop);
                }
            }
            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    BlockPos target = centerPos.offset(i, 0, j);
                    BlockState targetState = level.getBlockState(target);
                    if (targetState.getBlock() == this) {
                        level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        } finally {
            REMOVING_BOARD.set(false);
        }
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return List.of();
    }

    @Override
    protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos,
                                        Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (itemStack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            BlockPos centerPos = getCenterPos(pos, state);
            if (level.getBlockEntity(centerPos) instanceof AbstractBoardGameBlockEntity boardBe) {
                Vec3 localHit = hitResult.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
                BoardPart part = state.getValue(PART);
                Direction facing = state.getValue(FACING);
                boolean handled = boardBe.handlePlayerInteract(serverPlayer, localHit, part, facing);
                return handled ? InteractionResult.SUCCESS : InteractionResult.PASS;
            }
        }
        return InteractionResult.PASS;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || !state.getValue(PART).isCenter()) {
            return null;
        }
        return createBoardTicker(type);
    }

    protected abstract <T extends BlockEntity> @Nullable BlockEntityTicker<T> createBoardTicker(BlockEntityType<T> type);
}
