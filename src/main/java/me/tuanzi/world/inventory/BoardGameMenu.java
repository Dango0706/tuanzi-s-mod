package me.tuanzi.world.inventory;

import me.tuanzi.block.board.AbstractBoardGameBlockEntity;
import me.tuanzi.game.board.BoardGamePhase;
import me.tuanzi.game.board.BoardGameType;
import me.tuanzi.init.ModMenuTypes;
import me.tuanzi.util.ModLog;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * 棋盘对局通用容器菜单：
 * 支持模式 0（房主开局设置）、模式 1（挑战者应战核对赌注）、模式 2（对局认输/和棋操作）。
 */
public class BoardGameMenu extends AbstractContainerMenu {
    public static final int MODE_HOST_SETUP = 0;
    public static final int MODE_CHALLENGER_ACCEPT = 1;
    public static final int MODE_MATCH_ACTIONS = 2;
    public static final int DATA_COUNT = 12;

    private final Container hostWagerContainer;
    private final SimpleContainer challengerContainer = new SimpleContainer(1);
    private final ContainerData data;
    private final @Nullable AbstractBoardGameBlockEntity boardEntity;

    public BoardGameMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(1), new SimpleContainerData(DATA_COUNT), MODE_HOST_SETUP, null);
    }

    public BoardGameMenu(
            int containerId,
            Inventory playerInventory,
            Container hostWagerContainer,
            ContainerData data,
            int initialMode,
            @Nullable AbstractBoardGameBlockEntity boardEntity
    ) {
        super(ModMenuTypes.BOARD_GAME, containerId);
        this.hostWagerContainer = hostWagerContainer;
        this.data = data;
        this.boardEntity = boardEntity;
        checkContainerSize(hostWagerContainer, 1);
        checkContainerDataCount(data, DATA_COUNT);

        // Slot 0: 房主赌注槽（房主设置可编辑；挑战者应战为只读展示；对局中隐藏禁用）
        this.addSlot(new Slot(hostWagerContainer, 0, 26, 48, Slot.Section.INPUT) {
            @Override
            public boolean isActive() {
                return getMode() != MODE_MATCH_ACTIONS;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return getMode() == MODE_HOST_SETUP && (boardEntity == null || boardEntity.isHost(playerInventory.player));
            }

            @Override
            public boolean mayPickup(Player player) {
                return getMode() == MODE_HOST_SETUP && (boardEntity == null || boardEntity.isHost(player));
            }
        });

        // Slot 1: 挑战者等额赌注投入槽（仅挑战者应战且房主设了赌注时激活）
        this.addSlot(new Slot(challengerContainer, 0, 134, 48, Slot.Section.INPUT) {
            @Override
            public boolean isActive() {
                return getMode() == MODE_CHALLENGER_ACCEPT && isWagerEnabled();
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return isActive();
            }

            @Override
            public boolean mayPickup(Player player) {
                return isActive();
            }
        });

        // Slots 2..37: 玩家 36 格背包（对局操作面板不需要背包槽）
        int invY = 112;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, invY + row * 18, Slot.Section.INVENTORY) {
                    @Override
                    public boolean isActive() {
                        return getMode() != MODE_MATCH_ACTIONS;
                    }
                });
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, invY + 58, Slot.Section.HOTBAR) {
                @Override
                public boolean isActive() {
                    return getMode() != MODE_MATCH_ACTIONS;
                }
            });
        }

        this.addDataSlots(data);
    }

    public BlockPos getBlockPos() {
        int x = BlueprintTableMenu.reconstructInt(data.get(0), data.get(1));
        int y = data.get(2);
        int z = BlueprintTableMenu.reconstructInt(data.get(3), data.get(4));
        return new BlockPos(x, y, z);
    }

    public int getMode() {
        return data.get(5);
    }

    public BoardGameType getGameType() {
        int ord = data.get(6);
        BoardGameType[] values = BoardGameType.values();
        return (ord >= 0 && ord < values.length) ? values[ord] : BoardGameType.GOMOKU;
    }

    public boolean isHostFirst() {
        return data.get(7) != 0;
    }

    public boolean isWagerEnabled() {
        return data.get(8) != 0;
    }

    public boolean hasDrawOfferFromOpponent() {
        return data.get(9) != 0;
    }

    public boolean hasDrawOfferFromSelf() {
        return data.get(10) != 0;
    }

    public BoardGamePhase getPhase() {
        return BoardGamePhase.fromOrdinal(data.get(11));
    }

    public ItemStack getHostWagerStack() {
        return this.slots.get(0).getItem();
    }

    public ItemStack getChallengerWagerStack() {
        return this.slots.get(1).getItem();
    }

    public boolean isWagerMatched() {
        if (!isWagerEnabled()) {
            return true;
        }
        ItemStack host = getHostWagerStack();
        ItemStack chal = getChallengerWagerStack();
        return !host.isEmpty()
                && !chal.isEmpty()
                && ItemStack.isSameItemSameComponents(host, chal)
                && chal.getCount() == host.getCount();
    }

    public void clearChallengerWagerWithoutDrop() {
        this.challengerContainer.setItem(0, ItemStack.EMPTY);
    }

    /**
     * 服务端一键从挑战者背包匹配并填入与房主完全相同的赌注物品与数量。
     */
    public void autoFillChallengerWager(ServerPlayer challenger) {
        if (boardEntity == null || getMode() != MODE_CHALLENGER_ACCEPT || !boardEntity.isWagerEnabled()) {
            return;
        }
        ItemStack required = boardEntity.getHostWager();
        if (required.isEmpty()) {
            return;
        }

        // 若槽位 1 中现有不匹配物品，先退回背包
        ItemStack existing = challengerContainer.getItem(0);
        if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, required)) {
            ItemStack refund = existing.copy();
            if (!challenger.getInventory().add(refund) && !refund.isEmpty()) {
                challenger.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(
                        challenger.level(), challenger.getX(), challenger.getY() + 0.5, challenger.getZ(), refund));
            }
            challengerContainer.setItem(0, ItemStack.EMPTY);
            existing = ItemStack.EMPTY;
        }

        int needCount = required.getCount();
        int currentCount = existing.isEmpty() ? 0 : existing.getCount();
        if (currentCount > needCount) {
            ItemStack excess = existing.split(currentCount - needCount);
            if (!challenger.getInventory().add(excess) && !excess.isEmpty()) {
                challenger.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(
                        challenger.level(), challenger.getX(), challenger.getY() + 0.5, challenger.getZ(), excess));
            }
            challengerContainer.setChanged();
            this.broadcastChanges();
            return;
        }
        if (currentCount == needCount) {
            return;
        }

        // 统计背包中可用总数量
        Inventory inv = challenger.getInventory();
        int availableInInv = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack invStack = inv.getItem(i);
            if (!invStack.isEmpty() && ItemStack.isSameItemSameComponents(invStack, required)) {
                availableInInv += invStack.getCount();
            }
        }
        int missing = needCount - currentCount;
        if (availableInInv < missing) {
            challenger.sendSystemMessage(Component.translatable(
                    "message.tuanzis_mod.board_game.not_enough_wager",
                    required.getHoverName(), needCount
            ).withStyle(ChatFormatting.RED));
            return;
        }

        // 从背包扣除差额并填充槽位 1
        int remaining = missing;
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack invStack = inv.getItem(i);
            if (!invStack.isEmpty() && ItemStack.isSameItemSameComponents(invStack, required)) {
                int take = Math.min(remaining, invStack.getCount());
                invStack.shrink(take);
                if (invStack.isEmpty()) {
                    inv.setItem(i, ItemStack.EMPTY);
                }
                remaining -= take;
            }
        }
        ItemStack filled = required.copy();
        filled.setCount(needCount);
        challengerContainer.setItem(0, filled);
        challengerContainer.setChanged();
        this.broadcastChanges();
        ModLog.debug(challenger, "【棋盘】挑战者自动填入等额赌注: " + filled);
    }

    @Override
    public boolean stillValid(Player player) {
        if (boardEntity == null) {
            return true;
        }
        if (boardEntity.isRemoved() || player.distanceToSqr(
                boardEntity.getBlockPos().getX() + 0.5,
                boardEntity.getBlockPos().getY() + 0.5,
                boardEntity.getBlockPos().getZ() + 0.5) > 64.0) {
            return false;
        }
        // 对局已进入结算态时自动关闭菜单
        return boardEntity.getPhase() != BoardGamePhase.FINISHED && boardEntity.getPhase() != BoardGamePhase.IDLE;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            int mode = getMode();
            if (index == 0 || index == 1) {
                if (!this.moveItemStackTo(stack, 2, 38, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (mode == MODE_HOST_SETUP) {
                    if (!this.moveItemStackTo(stack, 0, 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (mode == MODE_CHALLENGER_ACCEPT && isWagerEnabled()) {
                    if (!this.moveItemStackTo(stack, 1, 2, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    return ItemStack.EMPTY;
                }
            }
            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (stack.getCount() == copy.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        }
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        // 若挑战者未开局关闭菜单，临时赌注槽物品安全退回玩家
        this.clearContainer(player, this.challengerContainer);
    }
}
