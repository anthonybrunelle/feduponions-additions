package com.pantzer101.fuoadditions.compat;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;
import com.pantzer101.fuoadditions.sprinkler.SprinklerBlockEntity;
import com.pantzer101.fuoadditions.tidestar.TidestarGear;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for the Farmer's Delight knives and crops (Farmer's Delight is in the dev run). */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class FarmersDelightTests {

    private static ResourceLocation fd(String path) {
        return ResourceLocation.fromNamespaceAndPath(FarmersDelightCompat.MODID, path);
    }

    /** Both knives exist, count as knives, are made the right way and the Tidestar one never breaks. */
    @GameTest(template = "empty")
    public static void knivesWork(GameTestHelper helper) {
        if (!FarmersDelightCompat.loaded()) { helper.succeed(); return; }
        var level = helper.getLevel();
        var knives = TagKey.create(Registries.ITEM, fd("tools/knives"));
        var cKnives = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "tools/knife"));
        ItemStack sea = new ItemStack(FarmersDelightCompat.SEA_METAL_KNIFE.get());
        ItemStack tide = new ItemStack(FarmersDelightCompat.TIDESTAR_KNIFE.get());
        for (ItemStack knife : new ItemStack[] { sea, tide }) {
            helper.assertTrue(knife.is(knives) && knife.is(cKnives), knife.getItem() + " should be tagged as a knife");
            helper.assertTrue(knife.getItem().getClass().getName().equals("vectorwing.farmersdelight.common.item.KnifeItem"),
                    knife.getItem() + " should be a Farmer's Delight knife so it can cut on the cutting board");
        }
        helper.assertTrue(sea.getMaxDamage() > new ItemStack(BuiltInRegistries.ITEM.get(fd("iron_knife"))).getMaxDamage(),
                "The Sea Metal knife should outlast an iron knife");
        helper.assertTrue(tide.has(net.minecraft.core.component.DataComponents.UNBREAKABLE)
                && tide.has(net.minecraft.core.component.DataComponents.FIRE_RESISTANT), "The Tidestar knife should be unbreakable and fireproof");

        var craft = level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "sea_metal_knife"));
        helper.assertTrue(craft.isPresent() && craft.get().value().getResultItem(level.registryAccess()).is(sea.getItem()), "No Sea Metal knife recipe");

        var input = new SmithingRecipeInput(new ItemStack(TidestarGear.UPGRADE_TEMPLATE.get()),
                new ItemStack(BuiltInRegistries.ITEM.get(fd("netherite_knife"))), new ItemStack(FedUpOnionsAdditions.TIDESTAR_INGOT.get()));
        var smith = level.getRecipeManager().getRecipeFor(RecipeType.SMITHING, input, level);
        helper.assertTrue(smith.isPresent() && smith.get().value().assemble(input, level.registryAccess()).is(tide.getItem()),
                "A netherite knife should upgrade into the Tidestar knife");
        helper.succeed();
    }

    /** The Sprinkler speeds up Farmer's Delight crops, including rice (which isn't a minecraft:crops block). */
    @GameTest(template = "empty")
    public static void sprinklerBoostsFarmersDelightCrops(GameTestHelper helper) {
        helper.assertTrue(Blocks.WHEAT.defaultBlockState().is(SprinklerBlockEntity.BOOSTED), "Vanilla crops should still be boosted");
        if (FarmersDelightCompat.loaded()) {
            for (String crop : new String[] { "rice", "cabbages", "onions", "budding_tomatoes" }) {
                var block = BuiltInRegistries.BLOCK.get(fd(crop));
                helper.assertTrue(block != Blocks.AIR && block.defaultBlockState().is(SprinklerBlockEntity.BOOSTED), crop + " should be boosted by the Sprinkler");
            }
        }
        helper.succeed();
    }
}
