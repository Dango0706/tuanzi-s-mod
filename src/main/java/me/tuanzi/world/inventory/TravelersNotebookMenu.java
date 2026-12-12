package me.tuanzi.world.inventory;

import me.tuanzi.init.ModItems;
import me.tuanzi.init.ModMenuTypes;
import me.tuanzi.item.TravelersNotebookItem;
import me.tuanzi.util.ItemStackNbtHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public class TravelersNotebookMenu extends AbstractContainerMenu {

    private final Player player;
    private final ItemStack notebook;
    private final int blockedSlot;
    private boolean isLoading = false;
    private final SimpleContainer container = new SimpleContainer(27) {
        @Override
        public void setChanged() {
            super.setChanged();
            TravelersNotebookMenu.this.slotsChanged(this);
        }
    };

    public TravelersNotebookMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, null);
    }

    public TravelersNotebookMenu(int containerId, Inventory playerInventory, InteractionHand hand) {
        super(ModMenuTypes.TRAVELERS_NOTEBOOK, containerId);
        this.player = playerInventory.player;

        ItemStack foundNotebook = ItemStack.EMPTY;
        int resolvedSlot = -1;
        if (hand != null) {
            ItemStack candidate = this.player.getItemInHand(hand);
            if (candidate.is(ModItems.TRAVELERS_NOTEBOOK)) {
                foundNotebook = candidate;
                resolvedSlot = (hand == InteractionHand.MAIN_HAND)
                        ? playerInventory.getSelectedSlot()
                        : Inventory.SLOT_OFFHAND;
            }
        } else {
            if (this.player.getMainHandItem().is(ModItems.TRAVELERS_NOTEBOOK)) {
                foundNotebook = this.player.getMainHandItem();
                resolvedSlot = playerInventory.getSelectedSlot();
            } else if (this.player.getOffhandItem().is(ModItems.TRAVELERS_NOTEBOOK)) {
                foundNotebook = this.player.getOffhandItem();
                resolvedSlot = Inventory.SLOT_OFFHAND;
            }
        }
        this.notebook = foundNotebook;
        this.blockedSlot = resolvedSlot;

        // 加载内部存储物品
        this.isLoading = true;
        if (!this.notebook.isEmpty()) {
            CustomData customData = this.notebook.get(DataComponents.CUSTOM_DATA);
            if (customData != null) {
                CompoundTag tag = customData.copyTag();
                ListTag listTag = tag.getListOrEmpty("Items");
                for (int i = 0; i < listTag.size(); i++) {
                    CompoundTag itemTag = listTag.getCompoundOrEmpty(i);
                    int slotIdx = itemTag.getByteOr("Slot", (byte) 0) & 255;
                    if (slotIdx >= 0 && slotIdx < 27) {
                        ItemStack loadedStack = ItemStackNbtHelper.read(playerInventory.player.registryAccess(), itemTag.getCompoundOrEmpty("Item"));
                        this.container.setItem(slotIdx, loadedStack);
                    }
                }
            }
        }
        this.isLoading = false;

        // 添加 Slot 0 (燃料格)
        this.addSlot(new Slot(this.container, 0, 8, 18, Slot.Section.CONTAINER) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModItems.TELEPORTATION_PAPER);
            }
        });

        // 添加 Slot 1-26 (道标符石格)
        for (int i = 1; i < 27; i++) {
            int x = 8 + (i % 9) * 18;
            int y = 18 + (i / 9) * 18;
            this.addSlot(new Slot(this.container, i, x, y, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(ModItems.SIGNPOST_RUNE) && me.tuanzi.item.SignpostRuneItem.isRuneBound(stack);
                }
            });
        }

        // 玩家背包物品栏
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                int invIndex = c + r * 9 + 9;
                if (invIndex == this.blockedSlot) {
                    this.addSlot(new Slot(playerInventory, invIndex, 8 + c * 18, 84 + r * 18, Slot.Section.INVENTORY) {
                        @Override
                        public boolean mayPickup(Player p) {
                            return false;
                        }

                        @Override
                        public boolean mayPlace(ItemStack stack) {
                            return false;
                        }
                    });
                } else {
                    this.addSlot(new Slot(playerInventory, invIndex, 8 + c * 18, 84 + r * 18, Slot.Section.INVENTORY));
                }
            }
        }

        // 玩家快捷栏物品栏
        for (int c = 0; c < 9; c++) {
            int invIndex = c;
            if (invIndex == this.blockedSlot) {
                this.addSlot(new Slot(playerInventory, invIndex, 8 + c * 18, 142, Slot.Section.HOTBAR) {
                    @Override
                    public boolean mayPickup(Player p) {
                        return false;
                    }

                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
            } else {
                this.addSlot(new Slot(playerInventory, invIndex, 8 + c * 18, 142, Slot.Section.HOTBAR));
            }
        }
    }

    @Override
    public boolean stillValid(Player player) {
        if (this.notebook.isEmpty()) {
            return false;
        }
        if (this.blockedSlot == Inventory.SLOT_OFFHAND) {
            return player.getOffhandItem() == this.notebook;
        }
        if (this.blockedSlot >= 0 && this.blockedSlot < player.getInventory().getContainerSize()) {
            return player.getInventory().getItem(this.blockedSlot) == this.notebook;
        }
        return false;
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput clickType, Player player) {
        if (this.blockedSlot != -1) {
            if (clickType == ContainerInput.SWAP && button == this.blockedSlot) {
                return;
            }
            if (slotId >= 0 && slotId < this.slots.size()) {
                Slot slot = this.slots.get(slotId);
                if (slot.container == player.getInventory() && slot.getContainerSlot() == this.blockedSlot) {
                    return;
                }
            }
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (this.isLoading || this.player.level().isClientSide() || !stillValid(this.player)) {
            return;
        }
        saveContents(this.player, null);
    }

    private void saveContents(Player player, Integer overrideEnergy) {
        if (this.notebook.isEmpty() || player.level().isClientSide()) {
            return;
        }
        CompoundTag tag = new CompoundTag();
        CustomData customData = this.notebook.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            tag = customData.copyTag();
        }

        ListTag listTag = new ListTag();
        for (int i = 0; i < 27; i++) {
            ItemStack stack = this.container.getItem(i);
            if (!stack.isEmpty()) {
                CompoundTag itemTag = new CompoundTag();
                itemTag.putByte("Slot", (byte) i);
                itemTag.put("Item", ItemStackNbtHelper.write(player.registryAccess(), stack));
                listTag.add(itemTag);
            }
        }
        tag.put("Items", listTag);
        if (overrideEnergy != null) {
            tag.putInt("Energy", overrideEnergy);
        }

        this.notebook.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player.level().isClientSide()) {
            return;
        }
        if (!stillValid(player)) {
            if (player.isAlive()) {
                this.isLoading = true;
                this.clearContainer(player, this.container);
                this.isLoading = false;
            }
            return;
        }

        this.isLoading = true;
        // 1. 自动消耗传送纸充能
        ItemStack paperStack = this.container.getItem(0);
        int energy = TravelersNotebookItem.getEnergy(this.notebook);

        if (paperStack.is(ModItems.TELEPORTATION_PAPER) && paperStack.getCount() > 0) {
            int count = paperStack.getCount();
            if (energy < 64) {
                int toConsume = Math.min(64 - energy, count);
                int oldEnergy = energy;
                energy += toConsume;
                paperStack.shrink(toConsume);
                TravelersNotebookItem.setEnergy(this.notebook, energy);
                me.tuanzi.util.ModLog.debug(player, null, "旅者手札充能：消耗了 " + toConsume + " 张传送纸，能量由 " + oldEnergy + " 提升至 " + energy + "/64。");
            }
        }

        // 2. 返还剩余燃料
        if (!paperStack.isEmpty()) {
            player.getInventory().placeItemBackInInventory(paperStack, Prediction.SERVER_ONLY);
            this.container.setItem(0, ItemStack.EMPTY);
        }

        // 3. 将 1-26 格物品及最新能量值序列化保存至手札的 CUSTOM_DATA 中
        saveContents(player, energy);
        this.isLoading = false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack itemStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasItem()) {
            if (this.blockedSlot != -1 && slotIndex >= 27
                    && slot.container == player.getInventory()
                    && slot.getContainerSlot() == this.blockedSlot) {
                return ItemStack.EMPTY;
            }
            ItemStack slotStack = slot.getItem();
            itemStack = slotStack.copy();

            if (slotIndex < 27) {
                // 从容器移出到玩家背包
                if (!this.moveItemStackTo(slotStack, 27, 63, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                // 从玩家背包移入容器
                if (slotStack.is(ModItems.TELEPORTATION_PAPER)) {
                    // 燃料纸优先放入 Slot 0
                    if (!this.moveItemStackTo(slotStack, 0, 1, false)) {
                        // 无法移入燃料格，看看能不能移入其他格（但符石格不允许放纸，所以直接跳过）
                        return ItemStack.EMPTY;
                    }
                } else if (slotStack.is(ModItems.SIGNPOST_RUNE)) {
                    // 道标符石放入 Slot 1-26 (必须已绑定)
                    if (!me.tuanzi.item.SignpostRuneItem.isRuneBound(slotStack)) {
                        return ItemStack.EMPTY;
                    }
                    if (!this.moveItemStackTo(slotStack, 1, 27, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    return ItemStack.EMPTY; // 不属于手札可存物品
                }
            }

            if (slotStack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (slotStack.getCount() == itemStack.getCount()) {
                return ItemStack.EMPTY;
            }

            slot.onTake(player, slotStack);
        }
        return itemStack;
    }
}
