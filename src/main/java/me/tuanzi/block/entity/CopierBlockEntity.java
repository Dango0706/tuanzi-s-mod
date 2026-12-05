package me.tuanzi.block.entity;

import me.tuanzi.config.ModConfig;
import me.tuanzi.init.ModBlocks;
import me.tuanzi.init.ModItems;
import me.tuanzi.network.canvas.CopierActionC2SPacket;
import me.tuanzi.util.ModLog;
import me.tuanzi.world.canvas.CanvasDataCodec;
import me.tuanzi.world.canvas.CanvasFileStorage;
import me.tuanzi.world.canvas.CanvasMetadata;
import me.tuanzi.world.canvas.CanvasPermissionHelper;
import me.tuanzi.world.canvas.CanvasPrintCalculator;
import me.tuanzi.world.inventory.canvas.CopierMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * 复印机方块实体：输入打印模型母版与打印原料，校验权限后支持分批投料进度条复制与取消退料。
 */
public class CopierBlockEntity extends BlockEntity implements MenuProvider, WorldlyContainer {
    public static final int SLOT_MODEL = 0;
    public static final int SLOT_MATERIAL = 1;
    public static final int SLOT_OUTPUT = 2;

    public static final int STATUS_READY = 0;
    public static final int STATUS_NO_MODEL = 1;
    public static final int STATUS_NO_MATERIAL = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_DISABLED = 4;
    public static final int STATUS_CORRUPTED = 5;
    public static final int STATUS_COPYING = 6;
    public static final int STATUS_WAITING_MATERIAL = 7;

    public static final int MATERIAL_CONSUME_PER_TICK = 2;
    private static final int[] HOPPER_INPUT_SLOTS = {SLOT_MATERIAL};
    private static final int[] HOPPER_OUTPUT_SLOTS = {SLOT_OUTPUT};

    private final NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
    private boolean copying = false;
    private int copyTotalCost = 0;
    private int copyConsumed = 0;

    private int cachedStatus = STATUS_NO_MODEL;
    private int cachedCost = 0;

    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            recomputeStats();
            return switch (index) {
                case 0 -> worldPosition.getX() & 0xFFFF;
                case 1 -> worldPosition.getX() >>> 16;
                case 2 -> worldPosition.getY();
                case 3 -> worldPosition.getZ() & 0xFFFF;
                case 4 -> worldPosition.getZ() >>> 16;
                case 5 -> cachedStatus;
                case 6 -> cachedCost & 0xFFFF;
                case 7 -> cachedCost >>> 16;
                case 8 -> copying ? 1 : 0;
                case 9 -> copyConsumed & 0xFFFF;
                case 10 -> copyConsumed >>> 16;
                case 11 -> copyTotalCost & 0xFFFF;
                case 12 -> copyTotalCost >>> 16;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 13;
        }
    };

    public CopierBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.COPIER_BLOCK_ENTITY, pos, state);
    }

    public boolean isCopying() {
        return copying;
    }

    public int getCopyConsumed() {
        return copyConsumed;
    }

    public int getCopyTotalCost() {
        return copyTotalCost;
    }

    public int getCachedStatus() {
        recomputeStats();
        return cachedStatus;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CopierBlockEntity be) {
        be.tickCopyStep();
    }

    public void tickCopyStep() {
        if (!copying || this.level == null || this.level.isClientSide()) {
            return;
        }
        ItemStack model = items.get(SLOT_MODEL);
        if (model.isEmpty() || !model.is(ModBlocks.PRINTED_MODEL.asItem()) || !ModConfig.isAllowCanvasCopying()) {
            abortCopyWithDrop();
            return;
        }
        if (!canOutputAcceptModel(model)) {
            return;
        }

        if (copyConsumed < copyTotalCost) {
            ItemStack mat = items.get(SLOT_MATERIAL);
            if (!mat.isEmpty() && mat.is(ModItems.PRINT_MATERIAL)) {
                int remaining = copyTotalCost - copyConsumed;
                int take = Math.min(MATERIAL_CONSUME_PER_TICK, Math.min(remaining, mat.getCount()));
                if (take > 0) {
                    mat.shrink(take);
                    if (mat.isEmpty()) {
                        items.set(SLOT_MATERIAL, ItemStack.EMPTY);
                    }
                    copyConsumed += take;
                    setChanged();
                }
            }
        }

        if (copyConsumed >= copyTotalCost) {
            ItemStack copy = model.copyWithCount(1);
            ItemStack out = items.get(SLOT_OUTPUT);
            if (out.isEmpty()) {
                items.set(SLOT_OUTPUT, copy);
            } else if (ItemStack.isSameItemSameComponents(out, copy) && out.getCount() < out.getMaxStackSize()) {
                out.grow(1);
            } else {
                return;
            }
            CanvasMetadata meta = CanvasMetadata.read(model);
            int totalCost = copyTotalCost;
            this.copying = false;
            this.copyTotalCost = 0;
            this.copyConsumed = 0;
            recomputeStats();
            setChanged();
            this.level.playSound(null, this.worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.7F, 1.0F);
            ModLog.debug("【复印机】分批复制打印模型完成: uuid=" + meta.uuid() + ", cost=" + totalCost);
        }
    }

    private void abortCopyWithDrop() {
        int refund = this.copyConsumed;
        this.copying = false;
        this.copyTotalCost = 0;
        this.copyConsumed = 0;
        if (refund > 0 && this.level != null && !this.level.isClientSide()) {
            dropMaterialStacks(this.level, this.worldPosition, refund);
        }
        recomputeStats();
        setChanged();
    }

    private static void dropMaterialStacks(Level level, BlockPos pos, int count) {
        int remaining = count;
        while (remaining > 0) {
            int batch = Math.min(64, remaining);
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    new ItemStack(ModItems.PRINT_MATERIAL, batch));
            remaining -= batch;
        }
    }

    private boolean canOutputAcceptModel(ItemStack model) {
        ItemStack out = items.get(SLOT_OUTPUT);
        ItemStack singleCopy = model.copyWithCount(1);
        return out.isEmpty()
                || (ItemStack.isSameItemSameComponents(out, singleCopy) && out.getCount() < out.getMaxStackSize());
    }

    private int getMaterialCount() {
        ItemStack mat = items.get(SLOT_MATERIAL);
        return (!mat.isEmpty() && mat.is(ModItems.PRINT_MATERIAL)) ? mat.getCount() : 0;
    }

    private void recomputeStats() {
        if (this.level != null && this.level.isClientSide()) {
            return;
        }
        if (!ModConfig.isAllowCanvasCopying()) {
            cachedStatus = STATUS_DISABLED;
            cachedCost = 0;
            return;
        }
        ItemStack model = items.get(SLOT_MODEL);
        if (model.isEmpty() || !model.is(ModBlocks.PRINTED_MODEL.asItem())) {
            cachedStatus = STATUS_NO_MODEL;
            cachedCost = 0;
            return;
        }
        if (copying) {
            cachedCost = copyTotalCost;
            if (!canOutputAcceptModel(model)) {
                cachedStatus = STATUS_OUTPUT_FULL;
            } else if (getMaterialCount() > 0 || copyConsumed >= copyTotalCost) {
                cachedStatus = STATUS_COPYING;
            } else {
                cachedStatus = STATUS_WAITING_MATERIAL;
            }
            return;
        }

        CanvasMetadata meta = CanvasMetadata.read(model);
        if (meta.corrupted() || meta.uuid() == null || !CanvasFileStorage.hasSavedFile(meta.uuid())) {
            cachedStatus = STATUS_CORRUPTED;
            cachedCost = 0;
            return;
        }
        CanvasDataCodec.DecodeResult res = CanvasFileStorage.loadSaved(meta.uuid());
        if (res.corrupted() || res.data() == null) {
            cachedStatus = STATUS_CORRUPTED;
            cachedCost = 0;
            return;
        }
        cachedCost = CanvasPrintCalculator.calculate(res.data(), meta.printScale()).materialCost();
        if (cachedCost <= 0) {
            cachedCost = CanvasPrintCalculator.calculateMetadataFallbackCost(meta);
        }

        if (!canOutputAcceptModel(model)) {
            cachedStatus = STATUS_OUTPUT_FULL;
            return;
        }
        if (getMaterialCount() <= 0) {
            cachedStatus = STATUS_NO_MATERIAL;
            return;
        }
        cachedStatus = STATUS_READY;
    }

    public void handleAction(ServerPlayer player, int action) {
        if (action == CopierActionC2SPacket.ACTION_CANCEL) {
            if (!copying) {
                return;
            }
            int refund = this.copyConsumed;
            this.copying = false;
            this.copyTotalCost = 0;
            this.copyConsumed = 0;
            int remaining = refund;
            while (remaining > 0) {
                int batch = Math.min(64, remaining);
                ItemStack stack = new ItemStack(ModItems.PRINT_MATERIAL, batch);
                if (!player.getInventory().add(stack) && !stack.isEmpty() && this.level != null) {
                    Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5,
                            this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5, stack);
                }
                remaining -= batch;
            }
            recomputeStats();
            setChanged();
            player.containerMenu.broadcastChanges();
            player.sendSystemMessage(Component.translatable("message.tuanzis_mod.copier.cancelled", refund)
                    .withStyle(ChatFormatting.YELLOW));
            ModLog.debug(player, "【复印机】取消复印任务: refunded=" + refund);
            return;
        }

        if (action != CopierActionC2SPacket.ACTION_COPY || copying) {
            return;
        }
        recomputeStats();
        if (!ModConfig.isAllowCanvasCopying()) {
            player.sendSystemMessage(Component.translatable("message.tuanzis_mod.copier.disabled").withStyle(ChatFormatting.RED));
            return;
        }
        ItemStack model = items.get(SLOT_MODEL);
        if (model.isEmpty() || !model.is(ModBlocks.PRINTED_MODEL.asItem())) {
            player.sendSystemMessage(Component.translatable("message.tuanzis_mod.copier.err_no_model").withStyle(ChatFormatting.RED));
            return;
        }
        CanvasMetadata meta = CanvasMetadata.read(model);
        ServerPlayer onlineOwner = (meta.ownerUuid() != null && this.level != null && this.level.getServer() != null)
                ? this.level.getServer().getPlayerList().getPlayer(meta.ownerUuid())
                : null;
        if (!CanvasPermissionHelper.canCopyModel(meta, player, onlineOwner)) {
            player.sendSystemMessage(Component.translatable("message.tuanzis_mod.copier.err_no_permission").withStyle(ChatFormatting.RED));
            return;
        }
        if (cachedStatus == STATUS_CORRUPTED) {
            player.sendSystemMessage(Component.translatable("message.tuanzis_mod.copier.err_corrupted").withStyle(ChatFormatting.RED));
            return;
        }
        if (cachedStatus == STATUS_OUTPUT_FULL) {
            player.sendSystemMessage(Component.translatable("message.tuanzis_mod.copier.err_output_full").withStyle(ChatFormatting.RED));
            return;
        }
        if (cachedStatus == STATUS_NO_MATERIAL || cachedCost <= 0 || getMaterialCount() <= 0) {
            player.sendSystemMessage(Component.translatable("message.tuanzis_mod.copier.err_no_material").withStyle(ChatFormatting.RED));
            return;
        }

        this.copying = true;
        this.copyTotalCost = cachedCost;
        this.copyConsumed = 0;
        ModLog.debug(player, "【复印机】开启分批复制任务: uuid=" + meta.uuid() + ", totalCost=" + copyTotalCost);
        tickCopyStep();
        recomputeStats();
        setChanged();
        player.containerMenu.broadcastChanges();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? HOPPER_OUTPUT_SLOTS : HOPPER_INPUT_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack itemStack, @Nullable Direction direction) {
        return slot == SLOT_MATERIAL && itemStack.is(ModItems.PRINT_MATERIAL);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return slot == SLOT_OUTPUT;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.copyConsumed > 0 && this.level != null && !this.level.isClientSide()) {
            dropMaterialStacks(this.level, pos, this.copyConsumed);
        }
        this.copying = false;
        this.copyTotalCost = 0;
        this.copyConsumed = 0;
    }

    @Override
    public int getContainerSize() {
        return 3;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack s : items) {
            if (!s.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack res = ContainerHelper.removeItem(items, slot, amount);
        if (!res.isEmpty()) {
            setChanged();
        }
        return res;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return switch (slot) {
            case SLOT_MODEL -> stack.is(ModBlocks.PRINTED_MODEL.asItem());
            case SLOT_MATERIAL -> stack.is(ModItems.PRINT_MATERIAL);
            default -> false;
        };
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
        setChanged();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.tuanzis_mod.copier");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new CopierMenu(containerId, playerInventory, this, this.data);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items.clear();
        ContainerHelper.loadAllItems(input, items);
        copying = input.getBooleanOr("Copying", false);
        copyTotalCost = Math.max(0, input.getIntOr("CopyTotalCost", 0));
        copyConsumed = Math.max(0, input.getIntOr("CopyConsumed", 0));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putBoolean("Copying", copying);
        output.putInt("CopyTotalCost", copyTotalCost);
        output.putInt("CopyConsumed", copyConsumed);
    }
}
