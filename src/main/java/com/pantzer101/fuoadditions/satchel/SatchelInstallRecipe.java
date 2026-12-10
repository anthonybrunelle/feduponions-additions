package com.pantzer101.fuoadditions.satchel;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Satchel + a station block it doesn't have yet (anywhere in the grid) = the satchel with that station packed in. */
public class SatchelInstallRecipe extends CustomRecipe {
    public SatchelInstallRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !assemble(input, null).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack satchel = ItemStack.EMPTY;
        Station station = null;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.is(WorkstationSatchel.SATCHEL.get())) {
                if (!satchel.isEmpty()) return ItemStack.EMPTY;
                satchel = stack;
            } else {
                Station found = Station.installedBy(stack).orElse(null);
                if (found == null || station != null) return ItemStack.EMPTY;
                station = found;
            }
        }
        if (satchel.isEmpty() || station == null || !station.usable() || WorkstationSatchel.hasPacked(satchel, station)) {
            return ItemStack.EMPTY;
        }
        return WorkstationSatchel.withStation(satchel, station);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return WorkstationSatchel.INSTALL_RECIPE.get();
    }
}
