package com.pantzer101.fuoadditions.crate;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** The Storage Crate: double chest size, 1024 per slot. Spills its items when broken, like a chest. */
public class StorageCrateBlockEntity extends BlockEntity implements MenuProvider {
    /** Breaking is blocked (unless sneaking) at this many full stacks of stackable items... */
    public static final int SAFE_BREAK_STACKS = 50;
    /** ...or this many unstackable items. */
    public static final int SAFE_BREAK_UNSTACKABLES = 200;

    private final CrateItemHandler items = new CrateItemHandler(this::itemsChanged);

    public StorageCrateBlockEntity(BlockPos pos, BlockState state) {
        super(FedUpOnionsAdditions.STORAGE_CRATE_BLOCK_ENTITY.get(), pos, state);
    }

    public CrateItemHandler items() {
        return items;
    }

    private void itemsChanged() {
        setChanged(); // also updates comparators
    }

    /** Lets hoppers, pipes and Create funnels use the full 1024 per slot. */
    public static void registerCapability(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FedUpOnionsAdditions.STORAGE_CRATE_BLOCK_ENTITY.get(),
                (crate, side) -> crate.items);
    }

    /** Comparator signal: how full the crate is, from 0 to 15. */
    public int comparatorSignal() {
        float fullness = 0;
        boolean any = false;
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            fullness += stack.getCount() / (float) CrateItemHandler.limitFor(stack);
            any = true;
        }
        if (!any) return 0;
        return 1 + (int) (fullness / items.getSlots() * 14);
    }

    // ------------------------------------------------------------------ breaking

    /** True if breaking would spill 50+ full stacks or 200+ unstackable items. */
    public boolean tooFullToBreakSafely() {
        double stacks = 0;
        int unstackables = 0;
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            if (stack.getMaxStackSize() == 1) unstackables += stack.getCount();
            else stacks += stack.getCount() / (double) stack.getMaxStackSize();
        }
        return stacks >= SAFE_BREAK_STACKS || unstackables >= SAFE_BREAK_UNSTACKABLES;
    }

    /** Spills everything in normal-sized stacks, so 1024 dirt lands as 16 stacks of 64. */
    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i).copy();
            while (!stack.isEmpty()) {
                Block.popResource(level, pos, stack.split(stack.getMaxStackSize()));
            }
        }
        items.clear();
    }

    // ------------------------------------------------------------------ menu

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new StorageCrateMenu(id, inventory, this);
    }

    // ------------------------------------------------------------------ saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", items.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("inventory"));
    }
}
