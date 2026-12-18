package com.pantzer101.fuoadditions.tidestar;

import java.util.List;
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

    /** Template + bow + Tidestar Ingot in a smithing table gives the Starfall Bow. */
    @GameTest(template = "empty")
    public static void smithingMakesStarfallBow(GameTestHelper helper) {
        var level = helper.getLevel();
        var input = new SmithingRecipeInput(new ItemStack(TidestarGear.UPGRADE_TEMPLATE.get()), new ItemStack(Items.BOW),
                new ItemStack(FedUpOnionsAdditions.TIDESTAR_INGOT.get()));
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.SMITHING, input, level);
        helper.assertTrue(recipe.isPresent() && recipe.get().value().assemble(input, level.registryAccess()).is(FedUpOnionsAdditions.STARFALL_BOW.get()),
                "A bow should upgrade into the Starfall Bow");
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

    /** Tidestar gear and the Starfall Bow never break, even upgraded from worn netherite, and survive fire and lava. */
    @GameTest(template = "empty")
    public static void gearIsUnbreakableAndFireproof(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        List<ItemStack> stacks = new java.util.ArrayList<>();
        upgrades().values().forEach(item -> stacks.add(new ItemStack(item)));
        stacks.add(new ItemStack(FedUpOnionsAdditions.STARFALL_BOW.get()));
        ItemStack worn = new ItemStack(Items.NETHERITE_SWORD);
        worn.setDamageValue(500);
        var input = new SmithingRecipeInput(new ItemStack(TidestarGear.UPGRADE_TEMPLATE.get()), worn, new ItemStack(FedUpOnionsAdditions.TIDESTAR_INGOT.get()));
        stacks.add(level.getRecipeManager().getRecipeFor(RecipeType.SMITHING, input, level).orElseThrow().value().assemble(input, level.registryAccess()));

        for (ItemStack stack : stacks) {
            int before = stack.getDamageValue();
            stack.hurtAndBreak(1000, level, player, item -> {});
            helper.assertTrue(!stack.isEmpty() && stack.getDamageValue() == before, stack.getItem() + " took damage");
            helper.assertFalse(stack.isBarVisible(), stack.getItem() + " shouldn't show a durability bar");
            var entity = new net.minecraft.world.entity.item.ItemEntity(level, 0, 0, 0, stack);
            helper.assertTrue(entity.fireImmune(), stack.getItem() + " should survive fire and lava when dropped");
        }
        for (var item : List.of(FedUpOnionsAdditions.TIDESTAR_INGOT.get(), FedUpOnionsAdditions.TIDESTAR_NUGGET.get(), FedUpOnionsAdditions.TIDESTAR_BLOCK_ITEM.get())) {
            var entity = new net.minecraft.world.entity.item.ItemEntity(level, 0, 0, 0, new ItemStack(item));
            helper.assertTrue(entity.fireImmune(), item + " should survive fire and lava when dropped, like netherite");
        }
        helper.succeed();
    }

    /** Each armor piece has its bonus: helmet ender mask, chestplate piglin-neutral, leggings phantom-proof, boots swim speed. */
    @GameTest(template = "empty")
    public static void armorPiecesHaveTheirBonuses(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        var enderman = helper.spawn(net.minecraft.world.entity.EntityType.ENDERMAN, 1, 2, 1);
        ItemStack helmet = new ItemStack(TidestarGear.HELMET.get());
        helper.assertTrue(helmet.isEnderMask(player, enderman), "The helmet should let you look at endermen");
        helper.assertFalse(new ItemStack(TidestarGear.BOOTS.get()).isEnderMask(player, enderman), "Only the helmet hides your gaze");

        var wearer = helper.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, 3, 2, 3);
        helper.assertFalse(net.minecraft.world.entity.monster.piglin.PiglinAi.isWearingGold(wearer), "Nothing worn yet");
        wearer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(TidestarGear.CHESTPLATE.get()));
        helper.assertTrue(net.minecraft.world.entity.monster.piglin.PiglinAi.isWearingGold(wearer), "The chestplate should keep piglins neutral");

        var phantom = helper.spawn(net.minecraft.world.entity.EntityType.PHANTOM, 1, 5, 3);
        phantom.setTarget(wearer);
        helper.assertTrue(phantom.getTarget() == wearer, "A phantom should target someone without the leggings");
        phantom.setTarget(null);
        wearer.setItemSlot(EquipmentSlot.LEGS, new ItemStack(TidestarGear.LEGGINGS.get()));
        phantom.setTarget(wearer);
        helper.assertTrue(phantom.getTarget() == null, "Phantoms shouldn't target someone wearing the leggings");

        var swim = wearer.getAttribute(net.neoforged.neoforge.common.NeoForgeMod.SWIM_SPEED);
        double before = swim.getValue();
        wearer.setItemSlot(EquipmentSlot.FEET, new ItemStack(TidestarGear.BOOTS.get()));
        // Worn gear's attributes apply on the wearer's next tick
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(Math.abs(swim.getValue() - before * (1 + TidestarArmorItem.SWIM_BONUS)) < 1e-6,
                    "The boots should add swim speed, got " + swim.getValue() + " from " + before);
            helper.succeed();
        });
    }

    /** The exact numbers shown in the tooltip (attack damage there is 1 + the modifiers). */
    @GameTest(template = "empty")
    public static void toolStats(GameTestHelper helper) {
        String[] names = { "sword", "axe", "pickaxe", "shovel", "hoe" };
        Item[] tools = { TidestarGear.SWORD.get(), TidestarGear.AXE.get(), TidestarGear.PICKAXE.get(),
                TidestarGear.SHOVEL.get(), TidestarGear.HOE.get() };
        double[] expected = { 10, 12, 8, 8.5, 1 };
        for (int i = 0; i < tools.length; i++) {
            double shown = 1 + attack(new ItemStack(tools[i]));
            helper.assertTrue(Math.abs(shown - expected[i]) < 1e-6, "Tidestar " + names[i] + " should do " + expected[i] + ", got " + shown);
        }
        helper.assertTrue(TidestarGear.TIER.getSpeed() == 11.0f, "Mining speed should be 11");
        helper.assertTrue(TidestarGear.TIER.getEnchantmentValue() == 18, "Tool enchantability should be 18");
        helper.assertTrue(TidestarGear.ARMOR_MATERIAL.value().enchantmentValue() == 18, "Armor enchantability should be 18");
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

    /** The Tidal Wave hurts and throws back a nearby zombie, spares your wolf, then has to recharge. */
    @GameTest(template = "empty_large")
    public static void tidalWaveHitsMobsAndRecharges(GameTestHelper helper) {
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(7.5, 2, 7.5)));
        ItemStack sword = new ItemStack(TidestarGear.SWORD.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sword);

        var zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, new net.minecraft.world.phys.Vec3(9.5, 2, 7.5));
        var wolf = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.WOLF, new net.minecraft.world.phys.Vec3(5.5, 2, 7.5));
        wolf.tame(player);
        var far = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, new net.minecraft.world.phys.Vec3(7.5, 2, 14.5));
        double zombieX = zombie.getX();

        var result = sword.use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertTrue(result.getResult().consumesAction(), "The wave should go off");
        helper.assertTrue(TidestarSwordItem.cooldown(sword) == TidestarSwordItem.COOLDOWN_TICKS, "The wave should start recharging");
        helper.assertFalse(sword.use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "The wave shouldn't go off while recharging");

        // The crest rolls outward over a few ticks
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "The nearby zombie should be hurt");
            helper.assertTrue(zombie.getX() > zombieX + 0.3, "The zombie should be pushed away from the player");
            helper.assertTrue(zombie.getX() < zombieX + 4, "The push shouldn't launch it");
            helper.assertTrue(wolf.getHealth() == wolf.getMaxHealth(), "Your own wolf should be spared");
            helper.assertTrue(far.getHealth() == far.getMaxHealth(), "A zombie out of range should be untouched");
            helper.succeed();
        });
    }
}
