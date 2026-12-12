package com.pantzer101.fuoadditions.crate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The Storage Crate's 54 slots. Each slot holds 16 normal stacks of its item:
 * 1024 dirt, 256 ender pearls, 16 swords.
 * Vanilla can only save stacks of up to 99, so counts are saved separately from the item.
 */
public class CrateItemHandler extends ItemStackHandler {
    public static final int SLOTS = 54;
    public static final int STACKS_PER_SLOT = 16;

    private final Runnable onChanged;

    public CrateItemHandler(Runnable onChanged) {
        super(SLOTS);
        this.onChanged = onChanged;
    }

    /** How many of this item one slot can hold. */
    public static int limitFor(ItemStack stack) {
        return stack.getMaxStackSize() * STACKS_PER_SLOT;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64 * STACKS_PER_SLOT;
    }

    @Override
    protected int getStackLimit(int slot, ItemStack stack) {
        return limitFor(stack);
    }

    /** For slots that change a stack in place (the menu does this). */
    public void markChanged(int slot) {
        onContentsChanged(slot);
    }

    @Override
    protected void onContentsChanged(int slot) {
        onChanged.run();
    }

    public boolean isEmpty() {
        for (int i = 0; i < getSlots(); i++) {
            if (!getStackInSlot(i).isEmpty()) return false;
        }
        return true;
    }

    public void clear() {
        for (int i = 0; i < getSlots(); i++) stacks.set(i, ItemStack.EMPTY);
    }

    /** Merges matching items into as few slots as possible, then orders them A–Z by name (as shown, so renamed items use their new name), fullest first. */
    public void sort() {
        List<ItemStack> merged = new ArrayList<>();
        for (int i = 0; i < getSlots(); i++) {
            ItemStack stack = getStackInSlot(i).copy();
            for (ItemStack into : merged) {
                if (stack.isEmpty()) break;
                if (!ItemStack.isSameItemSameComponents(into, stack)) continue;
                int amount = Math.min(limitFor(into) - into.getCount(), stack.getCount());
                into.grow(amount);
                stack.shrink(amount);
            }
            if (!stack.isEmpty()) merged.add(stack);
        }
        merged.sort(Comparator.comparing((ItemStack s) -> s.getHoverName().getString(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString())
                .thenComparing(s -> s.getComponentsPatch().toString())
                .thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed()));
        clear();
        for (int i = 0; i < merged.size(); i++) stacks.set(i, merged.get(i));
        onContentsChanged(0);
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider registries) {
        ListTag items = new ListTag();
        for (int i = 0; i < getSlots(); i++) {
            ItemStack stack = getStackInSlot(i);
            if (stack.isEmpty()) continue;
            CompoundTag item = (CompoundTag) stack.copyWithCount(1).save(registries);
            item.putByte("Slot", (byte) i);
            item.putInt("Amount", stack.getCount());
            items.add(item);
        }
        CompoundTag tag = new CompoundTag();
        tag.put("Items", items);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider registries, CompoundTag tag) {
        clear();
        ListTag items = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag item = items.getCompound(i);
            int slot = item.getByte("Slot") & 0xFF;
            if (slot >= getSlots()) continue;
            int amount = item.getInt("Amount");
            ItemStack.parse(registries, item).ifPresent(stack -> {
                stack.setCount(Math.clamp(amount, 1, limitFor(stack)));
                stacks.set(slot, stack);
            });
        }
    }
}
