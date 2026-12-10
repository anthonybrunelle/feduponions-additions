package com.pantzer101.fuoadditions.building;

import java.util.ArrayList;
import java.util.List;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for building blocks and the slab-to-block recipe. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class BuildingTests {

    /** What a 3x3 grid crafts. Items fill the grid row by row; null is an empty slot. */
    private static ItemStack craft(GameTestHelper helper, Item... grid) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < 9; i++) stacks.add(i < grid.length && grid[i] != null ? new ItemStack(grid[i]) : ItemStack.EMPTY);
        var level = helper.getLevel();
        var input = CraftingInput.ofPositioned(3, 3, stacks).input(); // trimmed to its items, like a real crafting table
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static void expect(GameTestHelper helper, ItemStack result, Item item, String what) {
        helper.assertTrue(result.is(item) && result.getCount() == 1, what + ": expected 1 " + item + ", got " + result);
    }

    @GameTest(template = "empty")
    public static void twoSlabsMakeABlock(GameTestHelper helper) {
        // Side by side, vanilla and this mod's slabs
        expect(helper, craft(helper, Items.OAK_SLAB, Items.OAK_SLAB), Items.OAK_PLANKS, "Oak slabs");
        expect(helper, craft(helper, Items.STONE_BRICK_SLAB, Items.STONE_BRICK_SLAB), Items.STONE_BRICKS, "Stone brick slabs side by side");
        expect(helper, craft(helper, FedUpOnionsAdditions.TIDESTONE_SLAB_ITEM.get(), FedUpOnionsAdditions.TIDESTONE_SLAB_ITEM.get()),
                FedUpOnionsAdditions.TIDESTONE_ITEM.get(), "Tidestone slabs");
        // Side by side in any row
        expect(helper, craft(helper, null, null, null, null, null, null, null, Items.COBBLESTONE_SLAB, Items.COBBLESTONE_SLAB),
                Items.COBBLESTONE, "Cobblestone slabs side by side in the bottom row");
        // Stacked: only the chiseled recipe, no conflict
        var level = helper.getLevel();
        List<ItemStack> stacked = new ArrayList<>(List.of(new ItemStack(Items.STONE_BRICK_SLAB), new ItemStack(Items.STONE_BRICK_SLAB)));
        var column = CraftingInput.of(1, 2, stacked);
        var results = level.getRecipeManager().getRecipesFor(RecipeType.CRAFTING, column, level).stream()
                .map(recipe -> recipe.value().assemble(column, level.registryAccess()).getItem()).toList();
        helper.assertTrue(results.equals(List.of(Items.CHISELED_STONE_BRICKS)),
                "Stacked stone brick slabs should only make chiseled stone bricks, got " + results);
        // Not stacked, not diagonal
        helper.assertTrue(craft(helper, Items.OAK_SLAB, null, null, Items.OAK_SLAB).isEmpty(), "Stacked oak slabs shouldn't make planks");
        helper.assertTrue(craft(helper, Items.OAK_SLAB, null, null, null, Items.OAK_SLAB).isEmpty(), "Diagonal slabs shouldn't make planks");
        helper.assertTrue(craft(helper, Items.OAK_SLAB, null, Items.OAK_SLAB).isEmpty(), "Slabs with a gap shouldn't make planks");
        // Not for mixed slabs or a single slab
        helper.assertTrue(craft(helper, Items.OAK_SLAB, Items.BIRCH_SLAB).isEmpty(), "Different slabs shouldn't craft anything");
        helper.assertTrue(craft(helper, Items.OAK_SLAB).isEmpty(), "One slab shouldn't make a block");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tidestoneShapesWork(GameTestHelper helper) {
        Item tidestone = FedUpOnionsAdditions.TIDESTONE_ITEM.get(), polished = FedUpOnionsAdditions.POLISHED_TIDESTONE_ITEM.get();
        ItemStack stairs = craft(helper, tidestone, null, null, tidestone, tidestone, null, tidestone, tidestone, tidestone);
        helper.assertTrue(stairs.is(FedUpOnionsAdditions.TIDESTONE_STAIRS_ITEM.get()) && stairs.getCount() == 4, "6 Tidestone -> 4 stairs, got " + stairs);
        ItemStack slabs = craft(helper, polished, polished, polished);
        helper.assertTrue(slabs.is(FedUpOnionsAdditions.POLISHED_TIDESTONE_SLAB_ITEM.get()) && slabs.getCount() == 6, "3 Polished -> 6 slabs, got " + slabs);
        ItemStack walls = craft(helper, tidestone, tidestone, tidestone, tidestone, tidestone, tidestone);
        helper.assertTrue(walls.is(FedUpOnionsAdditions.TIDESTONE_WALL_ITEM.get()) && walls.getCount() == 6, "6 Tidestone -> 6 walls, got " + walls);

        for (Block block : List.of(FedUpOnionsAdditions.TIDESTONE_STAIRS.get(), FedUpOnionsAdditions.TIDESTONE_SLAB.get(),
                FedUpOnionsAdditions.TIDESTONE_WALL.get(), FedUpOnionsAdditions.POLISHED_TIDESTONE_STAIRS.get(),
                FedUpOnionsAdditions.POLISHED_TIDESTONE_SLAB.get(), FedUpOnionsAdditions.POLISHED_TIDESTONE_WALL.get())) {
            helper.assertTrue(block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), block + " should need a pickaxe");
        }
        helper.assertTrue(FedUpOnionsAdditions.TIDESTONE_WALL.get().defaultBlockState().is(BlockTags.WALLS), "Walls should be in #walls to connect");

        // A double slab drops two
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, FedUpOnionsAdditions.TIDESTONE_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE));
        var drops = Block.getDrops(helper.getBlockState(pos), helper.getLevel(), helper.absolutePos(pos), null, null, new ItemStack(Items.IRON_PICKAXE));
        int count = drops.stream().mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(count == 2, "A double slab should drop 2, got " + count);
        helper.succeed();
    }

    /** Bunker Walls can be crafted (unsealed, so just a tough building block). Checked by id so the ingredients can change. */
    @GameTest(template = "empty")
    public static void bunkerWallRecipe(GameTestHelper helper) {
        var level = helper.getLevel();
        var recipe = level.getRecipeManager().byKey(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "bunker_wall"));
        helper.assertTrue(recipe.isPresent(), "No Bunker Wall recipe");
        ItemStack result = recipe.get().value().getResultItem(level.registryAccess());
        helper.assertTrue(result.is(FedUpOnionsAdditions.BUNKER_WALL_ITEM.get()), "The recipe should make Bunker Walls, got " + result);
        helper.assertFalse(FedUpOnionsAdditions.BUNKER_WALL.get().defaultBlockState()
                .getValue(com.pantzer101.fuoadditions.bunker.BunkerWallBlock.SEALED), "Placed Bunker Walls shouldn't be sealed");
        helper.succeed();
    }

    /** Tidestone is in the common stone tag (like granite or diorite), not the cobblestone ones. */
    @GameTest(template = "empty")
    public static void tidestoneIsStone(GameTestHelper helper) {
        Item t = FedUpOnionsAdditions.TIDESTONE_ITEM.get();
        helper.assertTrue(new ItemStack(t).is(net.neoforged.neoforge.common.Tags.Items.STONES), "Tidestone should be in #c:stones");
        helper.assertTrue(FedUpOnionsAdditions.TIDESTONE.get().defaultBlockState().is(net.neoforged.neoforge.common.Tags.Blocks.STONES),
                "Tidestone (block) should be in #c:stones");
        helper.assertTrue(craft(helper, t, t, t, t, null, t, t, t, t).isEmpty(), "Tidestone shouldn't make a furnace like cobblestone");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tidestoneBricks(GameTestHelper helper) {
        var level = helper.getLevel();
        Item polished = FedUpOnionsAdditions.POLISHED_TIDESTONE_ITEM.get(), bricks = FedUpOnionsAdditions.TIDESTONE_BRICKS_ITEM.get();
        Item slab = FedUpOnionsAdditions.TIDESTONE_BRICK_SLAB_ITEM.get();
        ItemStack made = craft(helper, polished, polished, null, polished, polished);
        helper.assertTrue(made.is(bricks) && made.getCount() == 4, "4 Polished Tidestone -> 4 bricks, got " + made);
        expect(helper, craft(helper, slab, slab), bricks, "Brick slabs side by side");
        // Smelting cracks them
        var smelt = new net.minecraft.world.item.crafting.SingleRecipeInput(new ItemStack(bricks));
        var cracked = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, smelt, level)
                .map(r -> r.value().assemble(smelt, level.registryAccess())).orElse(ItemStack.EMPTY);
        expect(helper, cracked, FedUpOnionsAdditions.CRACKED_TIDESTONE_BRICKS_ITEM.get(), "Smelted bricks");
        for (Block block : List.of(FedUpOnionsAdditions.TIDESTONE_BRICKS.get(), FedUpOnionsAdditions.CRACKED_TIDESTONE_BRICKS.get(),
                FedUpOnionsAdditions.TIDESTONE_BRICK_STAIRS.get(),
                FedUpOnionsAdditions.TIDESTONE_BRICK_SLAB.get(), FedUpOnionsAdditions.TIDESTONE_BRICK_WALL.get())) {
            helper.assertTrue(block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), block + " should need a pickaxe");
        }
        helper.succeed();
    }
}
