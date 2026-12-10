package com.pantzer101.fuoadditions.tidestar;

import java.util.Map;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for Tidestar gear. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class TidestarTests {

    private static Map<Item, Item> upgrades() {
        return Map.of(
                Items.NETHERITE_HELMET, TidestarGear.HELMET.get(), Items.NETHERITE_CHESTPLATE, TidestarGear.CHESTPLATE.get(),
                Items.NETHERITE_LEGGINGS, TidestarGear.LEGGINGS.get(), Items.NETHERITE_BOOTS, TidestarGear.BOOTS.get(),
                Items.NETHERITE_SWORD, TidestarGear.SWORD.get(), Items.NETHERITE_PICKAXE, TidestarGear.PICKAXE.get(),
                Items.NETHERITE_AXE, TidestarGear.AXE.get(), Items.NETHERITE_SHOVEL, TidestarGear.SHOVEL.get(),
                Items.NETHERITE_HOE, TidestarGear.HOE.get());
    }

    /** Template + netherite piece + Tidestar Ingot in a smithing table gives the Tidestar piece, keeping enchantments. */
    @GameTest(template = "empty")
    public static void smithingUpgradesEveryNetheritePiece(GameTestHelper helper) {
        var level = helper.getLevel();
        ItemStack template = new ItemStack(TidestarGear.UPGRADE_TEMPLATE.get());
        ItemStack ingot = new ItemStack(FedUpOnionsAdditions.TIDESTAR_INGOT.get());
        upgrades().forEach((netherite, tidestar) -> {
            ItemStack base = new ItemStack(netherite);
            base.setDamageValue(10);
            var input = new SmithingRecipeInput(template, base, ingot);
            var recipe = level.getRecipeManager().getRecipeFor(RecipeType.SMITHING, input, level);
            helper.assertTrue(recipe.isPresent(), "No Tidestar upgrade for " + netherite);
            ItemStack result = recipe.get().value().assemble(input, level.registryAccess());
            helper.assertTrue(result.is(tidestar), netherite + " upgrades into " + result.getItem() + " instead of " + tidestar);
            helper.assertTrue(result.getDamageValue() == 10, "The upgrade should keep the item's components (damage, enchantments)");
        });
        helper.succeed();
    }

    /** Every Tidestar piece beats its netherite version. */
    @GameTest(template = "empty")
    public static void tidestarBeatsNetherite(GameTestHelper helper) {
        upgrades().forEach((netherite, tidestar) -> {
            ItemStack n = new ItemStack(netherite), t = new ItemStack(tidestar);
            helper.assertTrue(t.getMaxDamage() > n.getMaxDamage(), tidestar + " should last longer than " + netherite);
            helper.assertTrue(t.has(net.minecraft.core.component.DataComponents.FIRE_RESISTANT), tidestar + " should survive lava like netherite");
            if (tidestar instanceof ArmorItem armor) {
                helper.assertTrue(armor.getDefense() > ((ArmorItem) netherite).getDefense(), tidestar + " should give more armor");
                helper.assertTrue(armor.getToughness() > ((ArmorItem) netherite).getToughness(), tidestar + " should give more toughness");
            } else if (tidestar != TidestarGear.HOE.get()) { // every hoe does 1 damage, like vanilla
                helper.assertTrue(attack(t) > attack(n), tidestar + " should hit harder than " + netherite);
            }
        });
        ItemStack pick = new ItemStack(TidestarGear.PICKAXE.get());
        helper.assertTrue(pick.getDestroySpeed(Blocks.STONE.defaultBlockState()) > new ItemStack(Items.NETHERITE_PICKAXE).getDestroySpeed(Blocks.STONE.defaultBlockState()),
                "The Tidestar pickaxe should mine faster");
        helper.assertTrue(pick.isCorrectToolForDrops(Blocks.ANCIENT_DEBRIS.defaultBlockState()), "The Tidestar pickaxe should mine ancient debris");
        helper.succeed();
    }

    private static double attack(ItemStack stack) {
        double[] total = { 0 };
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.is(Attributes.ATTACK_DAMAGE)) total[0] += modifier.amount();
        });
        return total[0];
    }

    /** The worn armor cycles through its frames, and every frame texture exists (a missing one shows as a checkerboard). */
    @GameTest(template = "empty")
    public static void wornArmorAnimates(GameTestHelper helper) {
        var frames = new java.util.HashSet<Integer>();
        for (long t = 0; t < 3L * TidestarArmorItem.FRAMES; t++) frames.add(TidestarArmorItem.frame(t));
        helper.assertTrue(frames.size() == TidestarArmorItem.FRAMES, "One loop should show every frame once");
        helper.assertTrue(TidestarArmorItem.frame(3L * TidestarArmorItem.FRAMES) == 0, "The animation should loop");
        for (int layer = 1; layer <= 2; layer++) {
            for (int frame = 0; frame < TidestarArmorItem.FRAMES; frame++) {
                String path = "/assets/" + FedUpOnionsAdditions.MODID + "/textures/models/armor/tidestar_layer_" + layer + "_" + frame + ".png";
                helper.assertTrue(TidestarTests.class.getResource(path) != null, "Missing armor frame " + path);
            }
        }
        helper.succeed();
    }

    /** Bunkers can hand out the template, and it can be duplicated. */
    @GameTest(template = "empty")
    public static void templateCanBeFoundAndDuplicated(GameTestHelper helper) {
        var level = helper.getLevel();
        var table = level.getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "chests/bunker_supplies")));
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, helper.absoluteVec(net.minecraft.world.phys.Vec3.ZERO))
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        boolean found = false;
        for (int i = 0; i < 200 && !found; i++) {
            found = table.getRandomItems(params).stream().anyMatch(s -> s.is(TidestarGear.UPGRADE_TEMPLATE.get()));
        }
        helper.assertTrue(found, "200 bunker supply barrels never had a Tidestar Upgrade Template");
        var dupe = level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "tidestar_upgrade_smithing_template"));
        helper.assertTrue(dupe.isPresent() && dupe.get().value().getResultItem(level.registryAccess()).getCount() == 2, "The template should duplicate into 2");
        helper.succeed();
    }
}
