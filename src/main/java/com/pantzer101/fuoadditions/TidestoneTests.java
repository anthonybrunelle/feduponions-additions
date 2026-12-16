package com.pantzer101.fuoadditions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for Tidestone world generation. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class TidestoneTests {

    @GameTest(template = "empty")
    public static void seaGlassPaneConnectsLikeGlass(GameTestHelper helper) {
        BlockPos pane = new BlockPos(1, 1, 1);
        helper.setBlock(pane, FedUpOnionsAdditions.SEA_GLASS_PANE.get());
        helper.setBlock(pane.east(), Blocks.GLASS_PANE);
        helper.assertBlockProperty(pane, net.minecraft.world.level.block.IronBarsBlock.EAST, true);
        helper.assertTrue(helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "sea_glass_pane")).isPresent(), "Missing Sea Glass Pane recipe");
        helper.succeed();
    }

    /** Create's crushing wheels turn Tidestone into Sea Glass Shards (only when Create is installed). */
    @GameTest(template = "empty")
    public static void createCrushesTidestoneIntoShards(GameTestHelper helper) {
        if (!net.neoforged.fml.ModList.get().isLoaded("create")) {
            helper.succeed(); // the recipe only exists with Create installed
            return;
        }
        var recipe = helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "sea_glass_shard_from_crushing"));
        helper.assertTrue(recipe.isPresent(), "Create didn't load the Tidestone crushing recipe");
        helper.assertTrue("create:crushing".equals(net.minecraft.core.registries.BuiltInRegistries.RECIPE_TYPE
                .getKey(recipe.get().value().getType()).toString()), "The recipe isn't a Create crushing recipe");
        helper.assertTrue(recipe.get().value().getResultItem(helper.getLevel().registryAccess()).is(FedUpOnionsAdditions.SEA_GLASS_SHARD.get()),
                "Crushing Tidestone doesn't give a Sea Glass Shard");
        var board = helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "sea_metal_ingot_from_broken_circuit_board_crushing"));
        helper.assertTrue(board.isPresent(), "Create didn't load the Broken Circuit Board crushing recipe");
        helper.assertTrue(board.get().value().getResultItem(helper.getLevel().registryAccess()).is(FedUpOnionsAdditions.SEA_METAL_INGOT.get()),
                "Crushing a Broken Circuit Board doesn't give a Sea Metal Ingot");
        helper.succeed();
    }

    /** The metals are crafted straight into ingots, with no raw step to smelt. Checked by id so the ingredients can change. */
    @GameTest(template = "empty")
    public static void metalsCraftStraightIntoIngots(GameTestHelper helper) {
        var level = helper.getLevel();
        String[][] recipes = { { "sea_metal_ingot", "Sea Metal Ingot" }, { "tidestar_ingot", "Tidestar Ingot" } };
        net.minecraft.world.item.Item[] results = { FedUpOnionsAdditions.SEA_METAL_INGOT.get(), FedUpOnionsAdditions.TIDESTAR_INGOT.get() };
        for (int i = 0; i < recipes.length; i++) {
            var recipe = level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, recipes[i][0]));
            helper.assertTrue(recipe.isPresent(), "No crafting recipe for the " + recipes[i][1]);
            helper.assertTrue(recipe.get().value().getType() == net.minecraft.world.item.crafting.RecipeType.CRAFTING
                    && recipe.get().value().getResultItem(level.registryAccess()).is(results[i]),
                    "The " + recipes[i][1] + " recipe should be a crafting recipe for the ingot");
        }
        helper.succeed();
    }

    /** Crafting shards into a block and back must give the same number of shards, or players can duplicate them. */
    @GameTest(template = "empty")
    public static void seaGlassBlockRoundTripIsFair(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        var registries = helper.getLevel().registryAccess();
        var toBlock = recipes.byKey(ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "sea_glass"));
        var toShards = recipes.byKey(ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "sea_glass_shard_from_block"));
        helper.assertTrue(toBlock.isPresent() && toShards.isPresent(), "Sea Glass block recipes are missing");

        long shardsIn = toBlock.get().value().getIngredients().stream().filter(i -> !i.isEmpty()).count();
        int blocksOut = toBlock.get().value().getResultItem(registries).getCount();
        int shardsBack = toShards.get().value().getResultItem(registries).getCount();
        helper.assertTrue(shardsBack * blocksOut == shardsIn,
                "Crafting " + shardsIn + " shards into " + blocksOut + " block(s) gives back " + shardsBack * blocksOut + " shards");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tidestoneSmeltsIntoSeaGlass(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SingleRecipeInput input = new SingleRecipeInput(new ItemStack(FedUpOnionsAdditions.TIDESTONE_ITEM.get()));
        for (RecipeType<? extends AbstractCookingRecipe> type : java.util.List.of(RecipeType.SMELTING, RecipeType.BLASTING)) {
            var recipe = level.getRecipeManager().getRecipeFor(type, input, level);
            helper.assertTrue(recipe.isPresent(), "No " + type + " recipe for Tidestone");
            helper.assertTrue(recipe.get().value().assemble(input, level.registryAccess()).is(FedUpOnionsAdditions.SEA_GLASS_SHARD.get()),
                    type + " of Tidestone doesn't give Sea Glass");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void polishedTidestone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var tidestone = new ItemStack(FedUpOnionsAdditions.TIDESTONE_ITEM.get());
        // 2x2 of Tidestone -> 4 Polished
        var grid = net.minecraft.world.item.crafting.CraftingInput.of(2, 2, java.util.List.of(tidestone, tidestone, tidestone, tidestone));
        var crafted = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(r -> r.value().assemble(grid, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.is(FedUpOnionsAdditions.POLISHED_TIDESTONE_ITEM.get()) && crafted.getCount() == 4,
                "4 Tidestone should craft 4 Polished Tidestone, got " + crafted);
        // Stonecutter: 1 -> 1
        var single = new SingleRecipeInput(tidestone);
        boolean cuts = level.getRecipeManager().getRecipesFor(RecipeType.STONECUTTING, single, level).stream()
                .anyMatch(r -> r.value().assemble(single, level.registryAccess()).is(FedUpOnionsAdditions.POLISHED_TIDESTONE_ITEM.get()));
        helper.assertTrue(cuts, "The stonecutter should make Polished Tidestone");
        // Mined with a pickaxe, it drops itself
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, FedUpOnionsAdditions.POLISHED_TIDESTONE.get());
        var drops = net.minecraft.world.level.block.Block.getDrops(helper.getBlockState(pos), level, helper.absolutePos(pos), null, null,
                new ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE));
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(FedUpOnionsAdditions.POLISHED_TIDESTONE_ITEM.get()), "Should drop itself, got " + drops);
        helper.succeed();
    }

    @GameTest(template = "empty_large")
    public static void riverPatchReplacesRiverbed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = new BlockPos(4, 1, 4);

        // A 7x7 sandy riverbed with water on top
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                helper.setBlock(center.offset(dx, 0, dz), Blocks.SAND);
                helper.setBlock(center.offset(dx, 1, dz), Blocks.WATER);
            }
        }

        ConfiguredFeature<?, ?> patch = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .get(ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "disk_tidestone_river"));
        helper.assertTrue(patch != null, "disk_tidestone_river feature is missing");
        patch.place(level, level.getChunkSource().getGenerator(), level.random, helper.absolutePos(center));

        int tidestone = 0;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (helper.getBlockState(center.offset(dx, 0, dz)).is(FedUpOnionsAdditions.TIDESTONE.get())) tidestone++;
                helper.assertBlockPresent(Blocks.WATER, center.offset(dx, 1, dz)); // the water stays untouched
            }
        }
        FedUpOnionsAdditions.LOGGER.info("Tidestone river patch replaced {} of 49 riverbed blocks", tidestone);
        helper.assertTrue(tidestone > 0, "The river patch placed no Tidestone");
        helper.succeed();
    }
}
