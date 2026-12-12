package me.tuanzi.block.board;

import me.tuanzi.entity.BoardSeatEntity;
import me.tuanzi.game.board.BoardGamePhase;
import me.tuanzi.game.board.BoardGameResult;
import me.tuanzi.game.board.BoardGameType;
import me.tuanzi.game.board.record.BoardGameRecordManager;
import me.tuanzi.game.board.record.BoardRecordMetadata;
import me.tuanzi.init.ModSounds;
import me.tuanzi.util.ModLog;
import me.tuanzi.world.inventory.BoardGameMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * 棋盘方块实体公共基类：
 * 统一管理 PVP 入座与阵营选择、等额物品赌注 / 友谊切磋、60 秒离座倒计时判负、
 * 认输与和棋协商、赌注托管与结算以及客户端状态同步。
 */
public abstract class AbstractBoardGameBlockEntity extends BlockEntity implements MenuProvider {
    public static final int AWAY_TIMEOUT_TICKS = 60 * 20;

    private static final String KEY_PHASE = "Phase";
    private static final String KEY_RESULT = "Result";
    private static final String KEY_HOST_UUID = "HostUuid";
    private static final String KEY_HOST_NAME = "HostName";
    private static final String KEY_HOST_IS_FIRST = "HostIsFirst";
    private static final String KEY_FIRST_UUID = "FirstUuid";
    private static final String KEY_FIRST_NAME = "FirstName";
    private static final String KEY_SECOND_UUID = "SecondUuid";
    private static final String KEY_SECOND_NAME = "SecondName";
    private static final String KEY_WAGER_ENABLED = "WagerEnabled";
    private static final String KEY_HOST_WAGER = "HostWager";
    private static final String KEY_CHALLENGER_WAGER = "ChallengerWager";
    private static final String KEY_FIRST_SEAT_UUID = "FirstSeatUuid";
    private static final String KEY_SECOND_SEAT_UUID = "SecondSeatUuid";
    private static final String KEY_FIRST_AWAY_TICKS = "FirstAwayTicks";
    private static final String KEY_SECOND_AWAY_TICKS = "SecondAwayTicks";
    private static final String KEY_DRAW_OFFER_UUID = "DrawOfferUuid";
    private static final String KEY_TURN_COUNT = "TurnCount";
    private static final String KEY_MOVE_HISTORY = "MoveHistory";
    private static final String KEY_MATCH_START_MILLIS = "MatchStartMillis";

    private BoardGamePhase phase = BoardGamePhase.IDLE;
    private BoardGameResult result = BoardGameResult.NONE;

    private @Nullable UUID hostUuid;
    private String hostName = "";
    private boolean hostIsFirst = true;

    private @Nullable UUID firstPlayerUuid;
    private String firstPlayerName = "";
    private @Nullable UUID secondPlayerUuid;
    private String secondPlayerName = "";

    private boolean wagerEnabled = false;
    private ItemStack hostWager = ItemStack.EMPTY;
    private ItemStack challengerWager = ItemStack.EMPTY;

    private @Nullable UUID firstSeatUuid;
    private @Nullable UUID secondSeatUuid;
    private @Nullable UUID waitingChallengerUuid;

    private int firstAwayTicks = 0;
    private int secondAwayTicks = 0;
    private @Nullable UUID drawOfferFromUuid;
    private int turnCount = 0;
    private final List<String> moveHistory = new ArrayList<>();
    private long matchStartEpochMillis = 0L;

    /**
     * 当前打开界面时的临时玩家视角（由 openBoardMenu 传入创建菜单）
     */
    private int pendingMenuMode = BoardGameMenu.MODE_HOST_SETUP;

    /**
     * 房主在等待配置期间操作的赌注容器（单格），直接同步至 hostWager。
     */
    private final SimpleContainer hostWagerContainer = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            // 仅在等待配置期由房主改槽时同步到 hostWager，避免开局锁定后清空界面槽位反清掉托管赌注
            if (phase == BoardGamePhase.WAITING) {
                ItemStack current = this.getItem(0);
                hostWager = current.isEmpty() ? ItemStack.EMPTY : current.copy();
                wagerEnabled = !hostWager.isEmpty();
                AbstractBoardGameBlockEntity.this.setChanged();
                syncUpdate();
            }
        }
    };

    protected AbstractBoardGameBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public abstract BoardGameType getGameType();

    protected abstract void resetBoardData();

    public abstract boolean isClickResetArea(Vec3 localHitPos, BoardPart part, Direction facing);

    public abstract boolean isFirstSideTurn();

    protected abstract boolean handleBoardClick(ServerPlayer player, boolean isFirstSide, Vec3 localHitPos, BoardPart part, Direction facing);

    protected abstract void saveBoardData(ValueOutput output);

    protected abstract void loadBoardData(ValueInput input);

    // ==================== 菜单数据同步 ====================

    public Container getHostWagerContainer() {
        return hostWagerContainer;
    }

    public ContainerData createMenuData(Player viewer) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> worldPosition.getX() & 0xFFFF;
                    case 1 -> worldPosition.getX() >>> 16;
                    case 2 -> worldPosition.getY();
                    case 3 -> worldPosition.getZ() & 0xFFFF;
                    case 4 -> worldPosition.getZ() >>> 16;
                    case 5 -> computeMenuModeFor(viewer);
                    case 6 -> getGameType().ordinal();
                    case 7 -> hostIsFirst ? 1 : 0;
                    case 8 -> (!hostWager.isEmpty() && wagerEnabled) ? 1 : 0;
                    case 9 -> (drawOfferFromUuid != null && !drawOfferFromUuid.equals(viewer.getUUID())) ? 1 : 0;
                    case 10 -> (drawOfferFromUuid != null && drawOfferFromUuid.equals(viewer.getUUID())) ? 1 : 0;
                    case 11 -> phase.ordinal();
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return BoardGameMenu.DATA_COUNT;
            }
        };
    }

    private int computeMenuModeFor(Player viewer) {
        if (phase == BoardGamePhase.PLAYING) {
            return BoardGameMenu.MODE_MATCH_ACTIONS;
        }
        if (phase == BoardGamePhase.WAITING) {
            if (hostUuid != null && hostUuid.equals(viewer.getUUID())) {
                return BoardGameMenu.MODE_HOST_SETUP;
            }
            return BoardGameMenu.MODE_CHALLENGER_ACCEPT;
        }
        return pendingMenuMode;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.tuanzis_mod." + getGameType().getId());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        int mode = computeMenuModeFor(player);
        return new BoardGameMenu(containerId, playerInventory, this.hostWagerContainer, createMenuData(player), mode, this);
    }

    private void openMenuFor(ServerPlayer player, int mode) {
        this.pendingMenuMode = mode;
        player.openMenu(this);
    }

    // ==================== 玩家右键主入口 ====================

    public boolean handlePlayerInteract(ServerPlayer player, Vec3 localHitPos, BoardPart part, Direction facing) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return false;
        }

        UUID playerUuid = player.getUUID();

        // 1. 若对局已结束（FINISHED）：只有点击棋盒才重置棋盘
        if (phase == BoardGamePhase.FINISHED) {
            if (isClickResetArea(localHitPos, part, facing)) {
                resetToIdle(true);
                player.sendSystemMessage(Component.translatable("message.tuanzis_mod.board_game.reset_done")
                        .withStyle(ChatFormatting.GREEN));
                ModLog.debug(player, "【棋盘】对局结束后点击棋盒重置棋盘: type=" + getGameType());
                return true;
            }
            player.sendSystemMessage(Component.translatable("message.tuanzis_mod.board_game.finished_hint")
                    .withStyle(ChatFormatting.YELLOW));
            return false;
        }

        // 2. 空闲态（IDLE）：第一位空手右键的玩家成为房主，坐下并打开开局设置界面
        if (phase == BoardGamePhase.IDLE) {
            resetBoardData();
            clearMoveHistory();
            this.matchStartEpochMillis = 0L;
            this.turnCount = 0;
            this.result = BoardGameResult.NONE;
            this.phase = BoardGamePhase.WAITING;
            this.hostUuid = playerUuid;
            this.hostName = player.getName().getString();
            this.hostIsFirst = true;
            this.wagerEnabled = false;
            this.hostWager = ItemStack.EMPTY;
            this.challengerWager = ItemStack.EMPTY;
            this.hostWagerContainer.setItem(0, ItemStack.EMPTY);
            this.drawOfferFromUuid = null;
            this.waitingChallengerUuid = null;
            this.firstAwayTicks = 0;
            this.secondAwayTicks = 0;

            sitPlayer(serverLevel, player, this.hostIsFirst);
            setChanged();
            syncUpdate();
            openMenuFor(player, BoardGameMenu.MODE_HOST_SETUP);
            ModLog.debug(player, "【棋盘】房主入座创建对局等待室: type=" + getGameType() + ", host=" + this.hostName);
            return true;
        }

        // 3. 等待态（WAITING）：
        if (phase == BoardGamePhase.WAITING) {
            clearWaitingChallengerIfInvalid(serverLevel);
            if (hostUuid != null && hostUuid.equals(playerUuid)) {
                // 房主重新右键棋盘：确保就座并重新打开开局设置界面
                ensureSeated(serverLevel, player, this.hostIsFirst);
                openMenuFor(player, BoardGameMenu.MODE_HOST_SETUP);
                return true;
            }
            if (this.waitingChallengerUuid != null && !this.waitingChallengerUuid.equals(playerUuid)) {
                player.sendSystemMessage(Component.translatable("message.tuanzis_mod.board_game.match_full")
                        .withStyle(ChatFormatting.RED));
                ModLog.debug(player, "【棋盘】拒绝第三人抢占等待期挑战者座位: currentChallenger=" + this.waitingChallengerUuid);
                return false;
            }
            // 第二位玩家（挑战者）空手右键：锁定挑战者身份、坐到对面座位并打开确认应战界面
            this.waitingChallengerUuid = playerUuid;
            boolean challengerIsFirst = !this.hostIsFirst;
            ensureSeated(serverLevel, player, challengerIsFirst);
            openMenuFor(player, BoardGameMenu.MODE_CHALLENGER_ACCEPT);
            ModLog.debug(player, "【棋盘】挑战者入座查看应战设置: type=" + getGameType() + ", challenger=" + player.getName().getString());
            return true;
        }

        // 4. 对局中（PLAYING）：
        if (phase == BoardGamePhase.PLAYING) {
            boolean isFirst = playerUuid.equals(firstPlayerUuid);
            boolean isSecond = playerUuid.equals(secondPlayerUuid);
            if (!isFirst && !isSecond) {
                player.sendSystemMessage(Component.translatable("message.tuanzis_mod.board_game.match_full")
                        .withStyle(ChatFormatting.RED));
                return false;
            }

            // 若玩家离座后回来右键棋盘，先让其坐回原位并清除离座倒计时
            if (!isPlayerSeatedOnSide(serverLevel, player, isFirst)) {
                sitPlayer(serverLevel, player, isFirst);
                if (isFirst) {
                    this.firstAwayTicks = 0;
                } else {
                    this.secondAwayTicks = 0;
                }
                setChanged();
                syncUpdate();
                player.sendSystemMessage(Component.translatable("message.tuanzis_mod.board_game.returned_to_seat")
                        .withStyle(ChatFormatting.GREEN));
                ModLog.debug(player, "【棋盘】玩家重新坐回棋盘，取消离座倒计时: side=" + (isFirst ? "FIRST" : "SECOND"));
                return true;
            }

            // 点击棋盒/重置区：打开对局操作菜单（认输 / 提议和棋），禁止直接清盘赖账
            if (isClickResetArea(localHitPos, part, facing)) {
                openMenuFor(player, BoardGameMenu.MODE_MATCH_ACTIONS);
                return true;
            }

            // 校验是否轮到该玩家回合
            boolean firstTurn = isFirstSideTurn();
            if (isFirst != firstTurn) {
                player.sendSystemMessage(Component.translatable("message.tuanzis_mod.board_game.not_your_turn")
                        .withStyle(ChatFormatting.YELLOW));
                return false;
            }

            boolean moved = handleBoardClick(player, isFirst, localHitPos, part, facing);
            if (moved) {
                // 若此前有未处理的和棋提议，正常落子后不影响或由玩家自行决定；此处保持提议直到拒绝对方或下一轮
                setChanged();
                syncUpdate();
            }
            return moved;
        }

        return false;
    }

    // ==================== GUI 操作动作 ====================

    public void toggleHostSide(ServerPlayer player) {
        if (phase != BoardGamePhase.WAITING || !isHost(player) || !(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        clearWaitingChallengerIfInvalid(serverLevel);
        ServerPlayer waitingChallenger = this.waitingChallengerUuid != null
                ? findOnlinePlayer(serverLevel, this.waitingChallengerUuid)
                : null;
        // 移除双方旧座位并切换到对面侧
        removeSeatEntity(serverLevel, this.firstSeatUuid);
        removeSeatEntity(serverLevel, this.secondSeatUuid);
        this.firstSeatUuid = null;
        this.secondSeatUuid = null;

        this.hostIsFirst = !this.hostIsFirst;
        sitPlayer(serverLevel, player, this.hostIsFirst);
        if (waitingChallenger != null && waitingChallenger.isAlive() && waitingChallenger.level() == serverLevel) {
            sitPlayer(serverLevel, waitingChallenger, !this.hostIsFirst);
        } else {
            this.waitingChallengerUuid = null;
        }
        setChanged();
        syncUpdate();
        ModLog.debug(player, "【棋盘】房主切换执子阵营: hostIsFirst=" + this.hostIsFirst);
    }

    public void confirmWaiting(ServerPlayer player) {
        if (phase != BoardGamePhase.WAITING || !isHost(player)) {
            return;
        }
        ItemStack stack = this.hostWagerContainer.getItem(0);
        this.hostWager = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
        this.wagerEnabled = !this.hostWager.isEmpty();
        setChanged();
        syncUpdate();
        player.closeContainer();
        player.sendSystemMessage(Component.translatable(
                this.wagerEnabled
                        ? "message.tuanzis_mod.board_game.waiting_with_wager"
                        : "message.tuanzis_mod.board_game.waiting_friendly",
                this.hostWager.getHoverName(), this.hostWager.getCount()
        ).withStyle(ChatFormatting.AQUA));
        ModLog.debug(player, "【棋盘】房主确认开局设置: wagerEnabled=" + wagerEnabled + ", wager=" + hostWager);
    }

    public void cancelWaiting(ServerPlayer player) {
        if (phase != BoardGamePhase.WAITING || !isHost(player)) {
            return;
        }
        player.closeContainer();
        cancelWaitingInternal(player);
    }

    private void cancelWaitingInternal(@Nullable ServerPlayer hostPlayer) {
        if (phase != BoardGamePhase.WAITING) {
            return;
        }
        ItemStack toReturn = !hostWager.isEmpty() ? hostWager.copy() : hostWagerContainer.getItem(0).copy();
        hostWager = ItemStack.EMPTY;
        hostWagerContainer.setItem(0, ItemStack.EMPTY);
        wagerEnabled = false;
        if (!toReturn.isEmpty()) {
            giveOrDropToUuid(hostUuid, toReturn);
            if (hostPlayer != null && hostPlayer.isAlive()) {
                hostPlayer.sendSystemMessage(Component.translatable("message.tuanzis_mod.board_game.wager_refunded")
                        .withStyle(ChatFormatting.YELLOW));
            }
        }
        resetToIdle(false);
        ModLog.debug(hostPlayer, "【棋盘】取消等待并退还房主赌注");
    }

    public void acceptChallenge(ServerPlayer challenger, ItemStack offeredStack) {
        if (phase != BoardGamePhase.WAITING || !(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        clearWaitingChallengerIfInvalid(serverLevel);
        if (this.waitingChallengerUuid != null && !this.waitingChallengerUuid.equals(challenger.getUUID())) {
            challenger.sendSystemMessage(Component.translatable("message.tuanzis_mod.board_game.match_full")
                    .withStyle(ChatFormatting.RED));
            challenger.closeContainer();
            ModLog.debug(challenger, "【棋盘】拒绝非锁定挑战者直接应战: locked=" + this.waitingChallengerUuid);
            return;
        }
        if (hostUuid == null || hostUuid.equals(challenger.getUUID())) {
            challenger.sendSystemMessage(Component.translatable("message.tuanzis_mod.board_game.cannot_play_self")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        // 确保房主仍在现场（或重新检查房主在线）
        ServerPlayer hostPlayer = findOnlinePlayer(serverLevel, hostUuid);
        if (hostPlayer == null || !hostPlayer.isAlive() || hostPlayer.level() != serverLevel) {
            challenger.sendSystemMessage(Component.translatable("message.tuanzis_mod.board_game.host_offline")
                    .withStyle(ChatFormatting.RED));
            cancelWaitingInternal(null);
            challenger.closeContainer();
            return;
        }

        // 同步最新 hostWager
        ItemStack hostSlot = this.hostWagerContainer.getItem(0);
        this.hostWager = hostSlot.isEmpty() ? ItemStack.EMPTY : hostSlot.copy();
        this.wagerEnabled = !this.hostWager.isEmpty();

        if (this.wagerEnabled) {
            if (offeredStack.isEmpty()
                    || !ItemStack.isSameItemSameComponents(this.hostWager, offeredStack)
                    || offeredStack.getCount() != this.hostWager.getCount()) {
                challenger.sendSystemMessage(Component.translatable("message.tuanzis_mod.board_game.wager_mismatch")
                        .withStyle(ChatFormatting.RED));
                return;
            }
            this.challengerWager = offeredStack.copy();
        } else {
            // 友谊切磋模式，若挑战者临时 slot 里放了东西则退回
            if (!offeredStack.isEmpty()) {
                giveOrDropToPlayer(challenger, offeredStack.copy());
            }
            this.challengerWager = ItemStack.EMPTY;
        }

        // 先切换为 PLAYING 并锁定双方赌注，再清空临时界面容器
        this.phase = BoardGamePhase.PLAYING;
        this.waitingChallengerUuid = null;
        this.hostWagerContainer.setItem(0, ItemStack.EMPTY);
        if (challenger.containerMenu instanceof BoardGameMenu bgMenu) {
            bgMenu.clearChallengerWagerWithoutDrop();
        }

        // 确立双方先/后手
        if (this.hostIsFirst) {
            this.firstPlayerUuid = this.hostUuid;
            this.firstPlayerName = this.hostName;
            this.secondPlayerUuid = challenger.getUUID();
            this.secondPlayerName = challenger.getName().getString();
        } else {
            this.firstPlayerUuid = challenger.getUUID();
            this.firstPlayerName = challenger.getName().getString();
            this.secondPlayerUuid = this.hostUuid;
            this.secondPlayerName = this.hostName;
        }

        resetBoardData();
        clearMoveHistory();
        this.matchStartEpochMillis = System.currentTimeMillis();
        this.turnCount = 0;
        this.result = BoardGameResult.NONE;
        this.firstAwayTicks = 0;
        this.secondAwayTicks = 0;
        this.drawOfferFromUuid = null;

        // 关闭双方可能还开着的设置窗口并确保入座
        if (hostPlayer.containerMenu instanceof BoardGameMenu) {
            hostPlayer.closeContainer();
        }
        challenger.closeContainer();
        ensureSeated(serverLevel, hostPlayer, this.hostIsFirst);
        ensureSeated(serverLevel, challenger, !this.hostIsFirst);

        setChanged();
        syncUpdate();
        level.playSound(null, this.worldPosition, ModSounds.BOARD_GAME_RESET, SoundSource.BLOCKS, 1.0F, 1.0F);

        Component startMsg = Component.translatable(
                "message.tuanzis_mod.board_game.match_started",
                this.firstPlayerName, this.secondPlayerName
        ).withStyle(ChatFormatting.GREEN);
        hostPlayer.sendSystemMessage(startMsg);
        challenger.sendSystemMessage(startMsg);
        ModLog.debug(challenger, "【棋盘】对局正式开始: first=" + firstPlayerName + ", second=" + secondPlayerName + ", wagerEnabled=" + wagerEnabled);
    }

    public void declineChallenge(ServerPlayer challenger) {
        if (phase != BoardGamePhase.WAITING) {
            challenger.closeContainer();
            return;
        }
        if (hostUuid != null && hostUuid.equals(challenger.getUUID())) {
            cancelWaiting(challenger);
            return;
        }
        challenger.closeContainer();
        if (this.waitingChallengerUuid != null && !this.waitingChallengerUuid.equals(challenger.getUUID())) {
            ModLog.debug(challenger, "【棋盘】忽略非当前等待挑战者的取消应战请求: locked=" + this.waitingChallengerUuid);
            return;
        }
        this.waitingChallengerUuid = null;
        if (this.level instanceof ServerLevel serverLevel) {
            boolean challengerSide = !this.hostIsFirst;
            UUID seatId = challengerSide ? this.firstSeatUuid : this.secondSeatUuid;
            if (challenger.getVehicle() instanceof BoardSeatEntity seat && seat.getUUID().equals(seatId)) {
                challenger.stopRiding();
            }
            removeSeatEntity(serverLevel, seatId);
            if (challengerSide) {
                this.firstSeatUuid = null;
            } else {
                this.secondSeatUuid = null;
            }
        }
        ModLog.debug(challenger, "【棋盘】挑战者取消应战并离座");
    }

    public void resign(ServerPlayer player) {
        if (phase != BoardGamePhase.PLAYING) {
            return;
        }
        UUID uuid = player.getUUID();
        if (uuid.equals(firstPlayerUuid)) {
            player.closeContainer();
            finishGame(BoardGameResult.FIRST_RESIGN);
        } else if (uuid.equals(secondPlayerUuid)) {
            player.closeContainer();
            finishGame(BoardGameResult.SECOND_RESIGN);
        }
    }

    public void offerOrAcceptDraw(ServerPlayer player) {
        if (phase != BoardGamePhase.PLAYING || !(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        UUID uuid = player.getUUID();
        if (!uuid.equals(firstPlayerUuid) && !uuid.equals(secondPlayerUuid)) {
            return;
        }

        if (this.drawOfferFromUuid == null) {
            this.drawOfferFromUuid = uuid;
            setChanged();
            syncUpdate();
            player.closeContainer();
            player.sendSystemMessage(Component.translatable("message.tuanzis_mod.board_game.draw_offer_sent")
                    .withStyle(ChatFormatting.AQUA));
            UUID opponentUuid = uuid.equals(firstPlayerUuid) ? secondPlayerUuid : firstPlayerUuid;
            ServerPlayer opponent = findOnlinePlayer(serverLevel, opponentUuid);
            if (opponent != null) {
                opponent.sendSystemMessage(Component.translatable(
                        "message.tuanzis_mod.board_game.draw_offer_received",
                        player.getName().getString()
                ).withStyle(ChatFormatting.GOLD));
            }
            ModLog.debug(player, "【棋盘】发起和棋请求: from=" + player.getName().getString());
        } else if (!this.drawOfferFromUuid.equals(uuid)) {
            player.closeContainer();
            finishGame(BoardGameResult.DRAW_AGREED);
        } else {
            player.sendSystemMessage(Component.translatable("message.tuanzis_mod.board_game.draw_offer_already_sent")
                    .withStyle(ChatFormatting.YELLOW));
        }
    }

    public void rejectDraw(ServerPlayer player) {
        if (phase != BoardGamePhase.PLAYING || this.drawOfferFromUuid == null) {
            return;
        }
        UUID uuid = player.getUUID();
        if ((!uuid.equals(firstPlayerUuid) && !uuid.equals(secondPlayerUuid)) || this.drawOfferFromUuid.equals(uuid)) {
            return;
        }
        UUID senderUuid = this.drawOfferFromUuid;
        this.drawOfferFromUuid = null;
        setChanged();
        syncUpdate();
        player.closeContainer();
        if (this.level instanceof ServerLevel serverLevel) {
            ServerPlayer sender = findOnlinePlayer(serverLevel, senderUuid);
            if (sender != null) {
                sender.sendSystemMessage(Component.translatable("message.tuanzis_mod.board_game.draw_offer_rejected")
                        .withStyle(ChatFormatting.RED));
            }
        }
        ModLog.debug(player, "【棋盘】拒绝了对手的和棋请求");
    }

    // ==================== 对局结算与 Tick 超时监控 ====================

    public void finishGame(BoardGameResult gameResult) {
        if (phase == BoardGamePhase.FINISHED) {
            return;
        }
        this.phase = BoardGamePhase.FINISHED;
        this.result = gameResult;
        this.drawOfferFromUuid = null;
        this.firstAwayTicks = 0;
        this.secondAwayTicks = 0;

        // 在结算清零赌注物品前快照本次对局的赌注描述，供棋谱元数据写入
        boolean hadWager = this.wagerEnabled && !this.hostWager.isEmpty();
        String wagerDesc = hadWager
                ? this.hostWager.getHoverName().getString() + " x" + this.hostWager.getCount()
                : "友谊切磋";

        // 分发或退还赌注
        if (this.wagerEnabled) {
            ItemStack hostPrize = this.hostWager.copy();
            ItemStack chalPrize = this.challengerWager.copy();
            this.hostWager = ItemStack.EMPTY;
            this.challengerWager = ItemStack.EMPTY;
            this.hostWagerContainer.setItem(0, ItemStack.EMPTY);

            if (gameResult.isFirstWinner()) {
                giveOrDropToUuid(firstPlayerUuid, hostPrize);
                giveOrDropToUuid(firstPlayerUuid, chalPrize);
            } else if (gameResult.isSecondWinner()) {
                giveOrDropToUuid(secondPlayerUuid, hostPrize);
                giveOrDropToUuid(secondPlayerUuid, chalPrize);
            } else {
                // 和棋：退还各自赌注
                giveOrDropToUuid(hostUuid, hostPrize);
                UUID challengerUuid = hostIsFirst ? secondPlayerUuid : firstPlayerUuid;
                giveOrDropToUuid(challengerUuid, chalPrize);
            }
        }

        // 关闭双方当前打开的棋盘操作窗口
        if (this.level instanceof ServerLevel serverLevel) {
            closeBoardMenuIfOpen(serverLevel, firstPlayerUuid);
            closeBoardMenuIfOpen(serverLevel, secondPlayerUuid);

            String winnerName = gameResult.isFirstWinner() ? firstPlayerName
                    : (gameResult.isSecondWinner() ? secondPlayerName : "");
            Component broadcastMsg = gameResult.isDraw()
                    ? Component.translatable("message.tuanzis_mod.board_game.result.draw." + gameResult.name().toLowerCase())
                    .withStyle(ChatFormatting.YELLOW)
                    : Component.translatable("message.tuanzis_mod.board_game.result.win", winnerName)
                    .withStyle(ChatFormatting.GOLD);

            sendMessageIfOnline(serverLevel, firstPlayerUuid, broadcastMsg);
            sendMessageIfOnline(serverLevel, secondPlayerUuid, broadcastMsg);

            // 静默导出本局棋谱至服务器“棋谱/<棋种>/”目录（0 步空局自动跳过，不在聊天栏刷屏）
            LocalDateTime endTime = LocalDateTime.now();
            LocalDateTime startTime = this.matchStartEpochMillis > 0L
                    ? LocalDateTime.ofInstant(Instant.ofEpochMilli(this.matchStartEpochMillis), ZoneId.systemDefault())
                    : endTime;
            BoardRecordMetadata recordMeta = new BoardRecordMetadata(
                    firstPlayerName,
                    secondPlayerName,
                    gameResult,
                    startTime,
                    endTime,
                    hadWager,
                    wagerDesc,
                    BoardRecordMetadata.DEFAULT_MOD_VERSION
            );
            BoardGameRecordManager.saveRecord(
                    serverLevel.getServer().getServerDirectory(),
                    getGameType(),
                    recordMeta,
                    this.moveHistory
            );
        }

        setChanged();
        syncUpdate();
        ModLog.debug("【棋盘】对局结束结算: result=" + gameResult + ", turns=" + turnCount + ", wagerEnabled=" + wagerEnabled);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AbstractBoardGameBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (be.phase != BoardGamePhase.PLAYING) {
            return;
        }

        boolean changed = false;
        boolean needSync = false;

        boolean firstSeated = be.isPlayerUuidSeatedOnSide(serverLevel, be.firstPlayerUuid, true);
        if (firstSeated) {
            if (be.firstAwayTicks > 0) {
                be.firstAwayTicks = 0;
                changed = true;
                needSync = true;
            }
        } else {
            be.firstAwayTicks++;
            changed = true;
            if (be.firstAwayTicks % 20 == 0) {
                needSync = true;
            }
            if (be.firstAwayTicks >= AWAY_TIMEOUT_TICKS) {
                ModLog.debug("【棋盘】先手方离座超时 60 秒判负: " + be.firstPlayerName);
                be.finishGame(BoardGameResult.FIRST_TIMEOUT);
                return;
            }
        }

        boolean secondSeated = be.isPlayerUuidSeatedOnSide(serverLevel, be.secondPlayerUuid, false);
        if (secondSeated) {
            if (be.secondAwayTicks > 0) {
                be.secondAwayTicks = 0;
                changed = true;
                needSync = true;
            }
        } else {
            be.secondAwayTicks++;
            changed = true;
            if (be.secondAwayTicks % 20 == 0) {
                needSync = true;
            }
            if (be.secondAwayTicks >= AWAY_TIMEOUT_TICKS) {
                ModLog.debug("【棋盘】后手方离座超时 60 秒判负: " + be.secondPlayerName);
                be.finishGame(BoardGameResult.SECOND_TIMEOUT);
                return;
            }
        }

        if (changed) {
            be.setChanged();
        }
        if (needSync) {
            be.syncUpdate();
        }
    }

    public void onSeatVacated(int seatSide, @Nullable UUID occupantUuid, UUID seatEntityUuid) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (seatSide == 0 && seatEntityUuid.equals(this.firstSeatUuid)) {
            this.firstSeatUuid = null;
        } else if (seatSide == 1 && seatEntityUuid.equals(this.secondSeatUuid)) {
            this.secondSeatUuid = null;
        }

        if (phase == BoardGamePhase.WAITING) {
            if (hostUuid != null && hostUuid.equals(occupantUuid)) {
                ServerPlayer hostPlayer = findOnlinePlayer(serverLevel, hostUuid);
                if (hostPlayer != null && hostPlayer.containerMenu instanceof BoardGameMenu) {
                    hostPlayer.closeContainer();
                }
                cancelWaitingInternal(hostPlayer);
            } else if (this.waitingChallengerUuid != null && this.waitingChallengerUuid.equals(occupantUuid)) {
                ServerPlayer challenger = findOnlinePlayer(serverLevel, occupantUuid);
                if (challenger != null && challenger.containerMenu instanceof BoardGameMenu) {
                    challenger.closeContainer();
                }
                this.waitingChallengerUuid = null;
                ModLog.debug(challenger, "【棋盘】等待期挑战者离座，已解锁挑战者席位");
            }
        } else if (phase == BoardGamePhase.PLAYING) {
            boolean isFirst = occupantUuid != null && occupantUuid.equals(firstPlayerUuid);
            boolean isSecond = occupantUuid != null && occupantUuid.equals(secondPlayerUuid);
            if (isFirst || isSecond) {
                String leaverName = isFirst ? firstPlayerName : secondPlayerName;
                Component warnMsg = Component.translatable("message.tuanzis_mod.board_game.player_left_seat", leaverName)
                        .withStyle(ChatFormatting.YELLOW);
                sendMessageIfOnline(serverLevel, firstPlayerUuid, warnMsg);
                sendMessageIfOnline(serverLevel, secondPlayerUuid, warnMsg);
                setChanged();
                syncUpdate();
                ModLog.debug("【棋盘】对局中玩家离座，开始 60 秒倒计时: " + leaverName);
            }
        }
    }

    /**
     * 棋盘被破坏或爆炸移除时调用：安全退还所有托管赌注并销毁座位实体。
     */
    public void refundAllWagersAndClearSeats() {
        ItemStack hostRefund = !hostWager.isEmpty() ? hostWager.copy() : hostWagerContainer.getItem(0).copy();
        ItemStack chalRefund = challengerWager.copy();
        this.hostWager = ItemStack.EMPTY;
        this.challengerWager = ItemStack.EMPTY;
        this.hostWagerContainer.setItem(0, ItemStack.EMPTY);

        if (!hostRefund.isEmpty()) {
            giveOrDropToUuid(hostUuid, hostRefund);
        }
        if (!chalRefund.isEmpty()) {
            UUID challengerUuid = hostIsFirst ? secondPlayerUuid : firstPlayerUuid;
            giveOrDropToUuid(challengerUuid, chalRefund);
        }

        if (this.level instanceof ServerLevel serverLevel) {
            removeSeatEntity(serverLevel, firstSeatUuid);
            removeSeatEntity(serverLevel, secondSeatUuid);
        }
        this.firstSeatUuid = null;
        this.secondSeatUuid = null;
        this.waitingChallengerUuid = null;
        this.phase = BoardGamePhase.IDLE;
        this.result = BoardGameResult.NONE;
        ModLog.debug("【棋盘】棋盘移除：已退还赌注并清理所有座位实体");
    }

    public void resetToIdle(boolean playSound) {
        if (this.level instanceof ServerLevel serverLevel) {
            removeSeatEntity(serverLevel, firstSeatUuid);
            removeSeatEntity(serverLevel, secondSeatUuid);
            if (playSound) {
                serverLevel.playSound(null, this.worldPosition, ModSounds.BOARD_GAME_RESET, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        }
        this.phase = BoardGamePhase.IDLE;
        this.result = BoardGameResult.NONE;
        this.hostUuid = null;
        this.hostName = "";
        this.hostIsFirst = true;
        this.firstPlayerUuid = null;
        this.firstPlayerName = "";
        this.secondPlayerUuid = null;
        this.secondPlayerName = "";
        this.wagerEnabled = false;
        this.hostWager = ItemStack.EMPTY;
        this.challengerWager = ItemStack.EMPTY;
        this.hostWagerContainer.setItem(0, ItemStack.EMPTY);
        this.firstSeatUuid = null;
        this.secondSeatUuid = null;
        this.waitingChallengerUuid = null;
        this.firstAwayTicks = 0;
        this.secondAwayTicks = 0;
        this.drawOfferFromUuid = null;
        this.turnCount = 0;
        this.matchStartEpochMillis = 0L;
        clearMoveHistory();
        resetBoardData();
        setChanged();
        syncUpdate();
    }

    // ==================== 座位计算与实体管理 ====================

    public @Nullable UUID getWaitingChallengerUuid() {
        return waitingChallengerUuid;
    }

    private void clearWaitingChallengerIfInvalid(ServerLevel serverLevel) {
        if (this.waitingChallengerUuid == null) {
            return;
        }
        ServerPlayer existing = findOnlinePlayer(serverLevel, this.waitingChallengerUuid);
        boolean challengerIsFirst = !this.hostIsFirst;
        if (existing == null || !existing.isAlive() || existing.level() != serverLevel
                || !isPlayerSeatedOnSide(serverLevel, existing, challengerIsFirst)) {
            UUID staleSeat = challengerIsFirst ? this.firstSeatUuid : this.secondSeatUuid;
            removeSeatEntity(serverLevel, staleSeat);
            if (challengerIsFirst) {
                this.firstSeatUuid = null;
            } else {
                this.secondSeatUuid = null;
            }
            this.waitingChallengerUuid = null;
        }
    }

    private void ensureSeated(ServerLevel serverLevel, ServerPlayer player, boolean isFirstSide) {
        if (!isPlayerSeatedOnSide(serverLevel, player, isFirstSide)) {
            sitPlayer(serverLevel, player, isFirstSide);
        }
    }

    private boolean isPlayerSeatedOnSide(ServerLevel serverLevel, ServerPlayer player, boolean isFirstSide) {
        UUID seatUuid = isFirstSide ? firstSeatUuid : secondSeatUuid;
        if (seatUuid == null) {
            return false;
        }
        return player.getVehicle() instanceof BoardSeatEntity seat && seat.getUUID().equals(seatUuid);
    }

    private boolean isPlayerUuidSeatedOnSide(ServerLevel serverLevel, @Nullable UUID playerUuid, boolean isFirstSide) {
        ServerPlayer player = findOnlinePlayer(serverLevel, playerUuid);
        if (player == null || !player.isAlive() || player.level() != serverLevel) {
            return false;
        }
        return isPlayerSeatedOnSide(serverLevel, player, isFirstSide);
    }

    public static final double SEAT_OFFSET_DISTANCE = 2.35;
    public static final double SEAT_Y_OFFSET = 0.30;

    private void sitPlayer(ServerLevel serverLevel, ServerPlayer player, boolean isFirstSide) {
        UUID oldSeatId = isFirstSide ? firstSeatUuid : secondSeatUuid;
        removeSeatEntity(serverLevel, oldSeatId);

        Direction facing = getBlockState().hasProperty(AbstractBoardGameBlock.FACING)
                ? getBlockState().getValue(AbstractBoardGameBlock.FACING)
                : Direction.NORTH;

        // 五子棋两方坐于棋盘左右两侧；象棋与国际象棋先手在 FACING 侧、后手在 FACING.getOpposite() 侧
        Direction seatDir;
        if (getGameType() == BoardGameType.GOMOKU) {
            seatDir = isFirstSide ? facing.getCounterClockWise() : facing.getClockWise();
        } else {
            seatDir = isFirstSide ? facing : facing.getOpposite();
        }

        double sx = worldPosition.getX() + 0.5 + seatDir.getStepX() * SEAT_OFFSET_DISTANCE;
        double sy = worldPosition.getY() + SEAT_Y_OFFSET;
        double sz = worldPosition.getZ() + 0.5 + seatDir.getStepZ() * SEAT_OFFSET_DISTANCE;

        BoardSeatEntity seat = new BoardSeatEntity(serverLevel, worldPosition, isFirstSide ? 0 : 1, player.getUUID());
        float lookYaw = seatDir.getOpposite().toYRot();
        seat.setPos(sx, sy, sz);
        seat.setYRot(lookYaw);
        seat.setXRot(0.0F);
        serverLevel.addFreshEntity(seat);

        if (isFirstSide) {
            this.firstSeatUuid = seat.getUUID();
        } else {
            this.secondSeatUuid = seat.getUUID();
        }

        if (player.isPassenger()) {
            player.stopRiding();
        }
        player.setYRot(lookYaw);
        player.setXRot(25.0F);
        player.startRiding(seat, true, true);
    }

    private void removeSeatEntity(ServerLevel serverLevel, @Nullable UUID seatUuid) {
        if (seatUuid == null) {
            return;
        }
        Entity entity = serverLevel.getEntity(seatUuid);
        if (entity != null && entity.isAlive()) {
            entity.ejectPassengers();
            entity.discard();
        }
    }

    // ==================== 物品发放与消息辅助 ====================

    private void giveOrDropToUuid(@Nullable UUID playerUuid, ItemStack stack) {
        if (stack.isEmpty() || !(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        ServerPlayer player = findOnlinePlayer(serverLevel, playerUuid);
        if (player != null && player.isAlive() && player.level() == serverLevel) {
            giveOrDropToPlayer(player, stack);
            return;
        }
        dropAtBoardCenter(stack);
    }

    private void giveOrDropToPlayer(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemStack copy = stack.copy();
        if (!player.getInventory().add(copy) && !copy.isEmpty()) {
            ItemEntity drop = new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), copy);
            player.level().addFreshEntity(drop);
        }
    }

    private void dropAtBoardCenter(ItemStack stack) {
        if (this.level != null && !stack.isEmpty()) {
            ItemEntity drop = new ItemEntity(this.level,
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, stack.copy());
            this.level.addFreshEntity(drop);
        }
    }

    private void sendMessageIfOnline(ServerLevel serverLevel, @Nullable UUID playerUuid, Component message) {
        ServerPlayer player = findOnlinePlayer(serverLevel, playerUuid);
        if (player != null) {
            player.sendSystemMessage(message);
        }
    }

    private void closeBoardMenuIfOpen(ServerLevel serverLevel, @Nullable UUID playerUuid) {
        ServerPlayer player = findOnlinePlayer(serverLevel, playerUuid);
        if (player != null && player.containerMenu instanceof BoardGameMenu) {
            player.closeContainer();
        }
    }

    private static @Nullable ServerPlayer findOnlinePlayer(ServerLevel serverLevel, @Nullable UUID uuid) {
        if (uuid == null) {
            return null;
        }
        ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(uuid);
        if (player != null) {
            return player;
        }
        return serverLevel.getPlayerByUUID(uuid) instanceof ServerPlayer levelPlayer ? levelPlayer : null;
    }

    public boolean isHost(Player player) {
        return hostUuid != null && hostUuid.equals(player.getUUID());
    }

    // ==================== NBT 序列化与客户端同步 ====================

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt(KEY_PHASE, phase.ordinal());
        output.putInt(KEY_RESULT, result.ordinal());
        output.putString(KEY_HOST_UUID, hostUuid != null ? hostUuid.toString() : "");
        output.putString(KEY_HOST_NAME, hostName);
        output.putBoolean(KEY_HOST_IS_FIRST, hostIsFirst);
        output.putString(KEY_FIRST_UUID, firstPlayerUuid != null ? firstPlayerUuid.toString() : "");
        output.putString(KEY_FIRST_NAME, firstPlayerName);
        output.putString(KEY_SECOND_UUID, secondPlayerUuid != null ? secondPlayerUuid.toString() : "");
        output.putString(KEY_SECOND_NAME, secondPlayerName);
        output.putBoolean(KEY_WAGER_ENABLED, wagerEnabled);
        output.store(KEY_HOST_WAGER, ItemStack.OPTIONAL_CODEC, hostWager);
        output.store(KEY_CHALLENGER_WAGER, ItemStack.OPTIONAL_CODEC, challengerWager);
        output.putString(KEY_FIRST_SEAT_UUID, firstSeatUuid != null ? firstSeatUuid.toString() : "");
        output.putString(KEY_SECOND_SEAT_UUID, secondSeatUuid != null ? secondSeatUuid.toString() : "");
        output.putInt(KEY_FIRST_AWAY_TICKS, firstAwayTicks);
        output.putInt(KEY_SECOND_AWAY_TICKS, secondAwayTicks);
        output.putString(KEY_DRAW_OFFER_UUID, drawOfferFromUuid != null ? drawOfferFromUuid.toString() : "");
        output.putInt(KEY_TURN_COUNT, turnCount);
        output.putLong(KEY_MATCH_START_MILLIS, matchStartEpochMillis);
        output.putString(KEY_MOVE_HISTORY, String.join("\n", moveHistory));
        saveBoardData(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.phase = BoardGamePhase.fromOrdinal(input.getIntOr(KEY_PHASE, 0));
        this.result = BoardGameResult.fromOrdinal(input.getIntOr(KEY_RESULT, 0));
        this.hostUuid = parseUuid(input.getStringOr(KEY_HOST_UUID, ""));
        this.hostName = input.getStringOr(KEY_HOST_NAME, "");
        this.hostIsFirst = input.getBooleanOr(KEY_HOST_IS_FIRST, true);
        this.firstPlayerUuid = parseUuid(input.getStringOr(KEY_FIRST_UUID, ""));
        this.firstPlayerName = input.getStringOr(KEY_FIRST_NAME, "");
        this.secondPlayerUuid = parseUuid(input.getStringOr(KEY_SECOND_UUID, ""));
        this.secondPlayerName = input.getStringOr(KEY_SECOND_NAME, "");
        this.wagerEnabled = input.getBooleanOr(KEY_WAGER_ENABLED, false);
        this.hostWager = input.read(KEY_HOST_WAGER, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.challengerWager = input.read(KEY_CHALLENGER_WAGER, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.hostWagerContainer.setItem(0, this.phase == BoardGamePhase.WAITING ? this.hostWager.copy() : ItemStack.EMPTY);
        this.firstSeatUuid = parseUuid(input.getStringOr(KEY_FIRST_SEAT_UUID, ""));
        this.secondSeatUuid = parseUuid(input.getStringOr(KEY_SECOND_SEAT_UUID, ""));
        this.firstAwayTicks = input.getIntOr(KEY_FIRST_AWAY_TICKS, 0);
        this.secondAwayTicks = input.getIntOr(KEY_SECOND_AWAY_TICKS, 0);
        this.drawOfferFromUuid = parseUuid(input.getStringOr(KEY_DRAW_OFFER_UUID, ""));
        this.turnCount = input.getIntOr(KEY_TURN_COUNT, 0);
        this.matchStartEpochMillis = input.getLongOr(KEY_MATCH_START_MILLIS, 0L);
        this.moveHistory.clear();
        String rawHistory = input.getStringOr(KEY_MOVE_HISTORY, "");
        if (!rawHistory.isEmpty()) {
            for (String line : rawHistory.split("\n")) {
                if (!line.isBlank()) {
                    this.moveHistory.add(line);
                }
            }
        }
        loadBoardData(input);
    }

    private static @Nullable UUID parseUuid(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public void syncUpdate() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    // ==================== Getter / Setter 供渲染与测试调用 ====================

    public BoardGamePhase getPhase() {
        return phase;
    }

    public BoardGameResult getResult() {
        return result;
    }

    public @Nullable UUID getHostUuid() {
        return hostUuid;
    }

    public String getHostName() {
        return hostName;
    }

    public boolean isHostIsFirst() {
        return hostIsFirst;
    }

    public @Nullable UUID getFirstPlayerUuid() {
        return firstPlayerUuid;
    }

    public String getFirstPlayerName() {
        return firstPlayerName;
    }

    public @Nullable UUID getSecondPlayerUuid() {
        return secondPlayerUuid;
    }

    public String getSecondPlayerName() {
        return secondPlayerName;
    }

    public boolean isWagerEnabled() {
        return wagerEnabled && !hostWager.isEmpty();
    }

    public ItemStack getHostWager() {
        return hostWager;
    }

    public ItemStack getChallengerWager() {
        return challengerWager;
    }

    public int getFirstAwaySeconds() {
        return Math.max(0, (AWAY_TIMEOUT_TICKS - firstAwayTicks + 19) / 20);
    }

    public int getSecondAwaySeconds() {
        return Math.max(0, (AWAY_TIMEOUT_TICKS - secondAwayTicks + 19) / 20);
    }

    public boolean isFirstAway() {
        return firstAwayTicks > 0;
    }

    public boolean isSecondAway() {
        return secondAwayTicks > 0;
    }

    public @Nullable UUID getDrawOfferFromUuid() {
        return drawOfferFromUuid;
    }

    public int getTurnCount() {
        return turnCount;
    }

    protected void incrementTurnCount() {
        this.turnCount++;
    }

    protected void recordMoveNotation(String notation) {
        if (notation != null && !notation.isBlank()) {
            this.moveHistory.add(notation);
        }
    }

    protected void clearMoveHistory() {
        this.moveHistory.clear();
    }

    public List<String> getMoveHistory() {
        return Collections.unmodifiableList(this.moveHistory);
    }
}
