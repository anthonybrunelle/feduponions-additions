package com.pantzer101.fuoadditions.building;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/**
 * Two matching slabs side by side craft back into the block they were made from. Works for every slab,
 * vanilla or modded: the block is found from the slab's own crafting recipe (three of a block in a row).
 * Stacked slabs are left alone, so chiseled blocks (two stone brick slabs stacked) still work.
 */
public class SlabToBlockRecipe extends CustomRecipe {
    public SlabToBlockRecipe(CraftingBookCategory category) {
        super(category);
    }

    /** Slab item -> the block item it's made from, rebuilt whenever the recipes change. */
    private static Map<Item, Item> slabToBlock = Map.of();
    private static RecipeManager builtFor;
    private static int builtFromCount = -1;

    @Override
    public boolean matches(CraftingInput input, Level level) {
        // Side by side in one row only (the grid arrives trimmed to its items): stacked slabs stay free for chiseled blocks
        if (input.ingredientCount() != 2 || input.width() != 2 || input.height() != 1) return false;
        ItemStack slab = onlyItem(input);
        return !slab.isEmpty() && slab.is(ItemTags.SLABS) && blockFor(level.getRecipeManager(), slab.getItem()) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack slab = onlyItem(input);
        Item block = slab.isEmpty() ? null : slabToBlock.get(slab.getItem());
        return block == null ? ItemStack.EMPTY : new ItemStack(block);
    }

    /** The one kind of item in the grid, or empty if there are different kinds. */
    private static ItemStack onlyItem(CraftingInput input) {
        ItemStack found = ItemStack.EMPTY;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) continue;
            if (found.isEmpty()) found = stack;
            else if (!stack.is(found.getItem())) return ItemStack.EMPTY;
        }
        return found;
    }

    /** The block a slab is made from, or null. */
    public static synchronized Item blockFor(RecipeManager recipes, Item slab) {
        List<RecipeHolder<CraftingRecipe>> all = recipes.getAllRecipesFor(RecipeType.CRAFTING);
        if (recipes != builtFor || all.size() != builtFromCount) {
            slabToBlock = build(all);
            builtFor = recipes;
            builtFromCount = all.size();
        }
        return slabToBlock.get(slab);
    }

    /** Every shaped recipe that turns three of one block into slabs. */
    private static Map<Item, Item> build(List<RecipeHolder<CraftingRecipe>> all) {
        Map<Item, Item> map = new HashMap<>();
        for (RecipeHolder<CraftingRecipe> holder : all) {
            if (!(holder.value() instanceof ShapedRecipe shaped)) continue;
            ItemStack result = shaped.getResultItem(RegistryAccess.EMPTY);
            if (!result.is(ItemTags.SLABS)) continue;
            List<Ingredient> parts = shaped.getIngredients().stream().filter(part -> !part.isEmpty()).toList();
            if (parts.size() != 3) continue;
            ItemStack[] options = parts.get(0).getItems();
            if (options.length == 0 || !(options[0].getItem() instanceof BlockItem)) continue;
            ItemStack base = options[0];
            if (parts.stream().allMatch(part -> part.test(base))) map.putIfAbsent(result.getItem(), base.getItem());
        }
        return map;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FedUpOnionsAdditions.SLAB_TO_BLOCK.get();
    }
}
