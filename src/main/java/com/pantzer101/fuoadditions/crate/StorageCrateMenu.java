package com.pantzer101.fuoadditions.crate;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * The Storage Crate screen: 6 rows of 9 like a double chest, then the player's inventory.
 * Vanilla menus assume a slot never holds more than one normal stack, so the few clicks that
 * would hand the player a whole 1024 stack are limited to one normal stack instead.
 */
public class StorageCrateMenu extends AbstractContainerMenu {
    public static final int ROWS = 6;
    private static final int CRATE_SLOTS = CrateItemHandler.SLOTS;
    private static final int PLAYER_SLOTS_END = CRATE_SLOTS + 36;

    /** Menu button id the screen sends (vanilla's button-click packet) to sort the crate. */
    public static final int SORT_BUTTON = 0;

    private final ContainerLevelAccess access;
    private final CrateItemHandler items;

    /** Client side: the contents arrive from the server through normal menu syncing. */
    public StorageCrateMenu(int id, Inventory inventory, RegistryFriendlyByteBuf extraData) {
        this(id, inventory, new CrateItemHandler(() -> {}), ContainerLevelAccess.NULL);
    }

    /** Server side. */
    public StorageCrateMenu(int id, Inventory inventory, StorageCrateBlockEntity crate) {
        this(id, inventory, crate.items(), ContainerLevelAccess.create(crate.getLevel(), crate.getBlockPos()));
    }

    private StorageCrateMenu(int id, Inventory inventory, CrateItemHandler items, ContainerLevelAccess access) {
        super(FedUpOnionsAdditions.STORAGE_CRATE_MENU.get(), id);
        this.access = access;
        this.items = items;

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new CrateSlot(items, col + row * 9, 8 + col * 18, 18 + row * 18));
            }
        }
        int playerTop = 18 + ROWS * 18 + 13;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, playerTop + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, playerTop + 58));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, FedUpOnionsAdditions.STORAGE_CRATE.get());
    }

    /** Middle-click in the crate's slots sorts it (the screen sends SORT_BUTTON). */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != SORT_BUTTON) return false;
        items.sort();
        access.execute((level, pos) -> level.playSound(null, pos, SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, 0.6f, 1.0f));
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> level.playSound(null, pos, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS,
                0.5f, level.random.nextFloat() * 0.1f + 0.9f));
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= 0 && slotId < CRATE_SLOTS) {
            Slot slot = slots.get(slotId);
            ItemStack inSlot = slot.getItem();
            boolean oversized = inSlot.getCount() > inSlot.getMaxStackSize();
            if (oversized && clickType == ClickType.SWAP) {
                // Number key: move one normal stack to that hotbar slot, if it's empty
                Inventory inventory = player.getInventory();
                if (inventory.getItem(button).isEmpty()) {
                    inventory.setItem(button, slot.remove(inSlot.getMaxStackSize()));
                }
                return;
            }
            if (oversized && clickType == ClickType.PICKUP && !getCarried().isEmpty()
                    && !ItemStack.isSameItemSameComponents(getCarried(), inSlot)) {
                return; // would swap the whole slot onto the cursor
            }
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        if (index < CRATE_SLOTS) {
            // Out of the crate: one normal stack per shift-click, not the whole 1024
            ItemStack portion = stack.copyWithCount(Math.min(stack.getCount(), stack.getMaxStackSize()));
            int size = portion.getCount();
            moveItemStackTo(portion, CRATE_SLOTS, PLAYER_SLOTS_END, true);
            int moved = size - portion.getCount();
            if (moved > 0) {
                stack.shrink(moved);
                if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
                else slot.setChanged();
            }
            return ItemStack.EMPTY; // vanilla repeats shift-clicks while this returns an item: stop after one
        }
        ItemStack before = stack.copy();
        boolean moved = moveItemStackTo(stack, 0, CRATE_SLOTS, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        // Vanilla repeats quick moves while this returns the same item: stop once a move does nothing
        return stack.getCount() == before.getCount() ? ItemStack.EMPTY : before;
    }

    /** Like vanilla, but unstackable items also merge into crate slots (up to 16). */
    @Override
    protected boolean moveItemStackTo(ItemStack stack, int start, int end, boolean reverse) {
        boolean moved = false;
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            boolean merging = pass == 0;
            for (int n = 0; n < end - start && !stack.isEmpty(); n++) {
                Slot slot = slots.get(reverse ? end - 1 - n : start + n);
                ItemStack existing = slot.getItem();
                if (merging) {
                    if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(stack, existing)) continue;
                    int room = slot.getMaxStackSize(existing) - existing.getCount();
                    if (room <= 0) continue;
                    int amount = Math.min(room, stack.getCount());
                    existing.grow(amount);
                    stack.shrink(amount);
                    slot.setChanged();
                    moved = true;
                } else if (existing.isEmpty() && slot.mayPlace(stack)) {
                    slot.setByPlayer(stack.split(Math.min(stack.getCount(), slot.getMaxStackSize(stack))));
                    slot.setChanged();
                    moved = true;
                }
            }
        }
        return moved;
    }

    /** A crate slot: holds up to the crate's limit and saves the crate when changed in place. */
    static class CrateSlot extends SlotItemHandler {
        private final CrateItemHandler items;

        CrateSlot(CrateItemHandler items, int index, int x, int y) {
            super(items, index, x, y);
            this.items = items;
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return CrateItemHandler.limitFor(stack);
        }

        @Override
        public void setChanged() {
            items.markChanged(getSlotIndex());
        }
    }
}
