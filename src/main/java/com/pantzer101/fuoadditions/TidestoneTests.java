package com.pantzer101.fuoadditions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.TrimMaterials;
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
    public static void seaGlassIsATrimMaterial(GameTestHelper helper) {
        ItemStack seaGlass = new ItemStack(FedUpOnionsAdditions.SEA_GLASS_SHARD.get());
        helper.assertTrue(seaGlass.is(ItemTags.TRIM_MATERIALS), "Sea Glass isn't in the trim materials tag, so smithing tables won't take it");
        var material = TrimMaterials.getFromIngredient(helper.getLevel().registryAccess(), seaGlass);
        helper.assertTrue(material.isPresent(), "No trim material is registered for Sea Glass");
        helper.assertTrue("fuoadditions_sea_glass".equals(material.get().value().assetName()), "Wrong trim asset name");
        helper.succeed();
    }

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
