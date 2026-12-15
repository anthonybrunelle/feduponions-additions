package com.pantzer101.fuoadditions.wither;

import java.util.ArrayList;
import java.util.List;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for the wither skeleton tweaks. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class WitherTests {

    private static ItemEntity drop(GameTestHelper helper, ItemStack stack) {
        return new ItemEntity(helper.getLevel(), 0, 0, 0, stack);
    }

    private static ItemStack worn(net.minecraft.world.item.Item item) {
        ItemStack stack = new ItemStack(item);
        stack.setDamageValue(stack.getMaxDamage() / 2);
        return stack;
    }

    private static boolean has(List<ItemEntity> drops, net.minecraft.world.item.Item item) {
        return drops.stream().anyMatch(d -> d.getItem().is(item));
    }

    @GameTest(template = "empty")
    public static void fragmentWhenNoSkull(GameTestHelper helper) {
        WitherSkeleton wither = helper.spawn(EntityType.WITHER_SKELETON, 1, 1, 1);
        var fragment = FedUpOnionsAdditions.WITHER_SKULL_FRAGMENT.get();

        // No skull and a lucky roll: a fragment, and everything else still drops (including a worn sword)
        List<ItemEntity> drops = new ArrayList<>(List.of(drop(helper, new ItemStack(Items.COAL)), drop(helper, worn(Items.STONE_SWORD))));
        WitherTweaks.adjustDrops(wither, drops, true);
        helper.assertTrue(has(drops, fragment), "A lucky wither skeleton without a skull should drop a fragment");
        helper.assertTrue(has(drops, Items.COAL) && has(drops, Items.STONE_SWORD), "Normal drops should stay");

        // An unlucky roll: nothing extra
        drops = new ArrayList<>(List.of(drop(helper, new ItemStack(Items.COAL))));
        WitherTweaks.adjustDrops(wither, drops, false);
        helper.assertFalse(has(drops, fragment), "No fragment on an unlucky roll");

        // A skull: no fragment, even when lucky
        drops = new ArrayList<>(List.of(drop(helper, new ItemStack(Items.WITHER_SKELETON_SKULL))));
        WitherTweaks.adjustDrops(wither, drops, true);
        helper.assertFalse(has(drops, fragment), "No fragment when the skull drops");

        // Roughly half of 1000 kills without a skull give a fragment
        int fragments = 0;
        for (int i = 0; i < 1000; i++) {
            drops = new ArrayList<>();
            WitherTweaks.adjustDrops(wither, drops);
            if (has(drops, fragment)) fragments++;
        }
        helper.assertTrue(fragments > 400 && fragments < 600, "Expected about 500 fragments in 1000 kills, got " + fragments);
        helper.succeed();
    }

    /** Nether skeletons become wither skeletons with the same gear, so a bow keeps it shooting. */
    @GameTest(template = "empty")
    public static void skeletonBecomesWitherSkeleton(GameTestHelper helper) {
        Skeleton skeleton = helper.spawn(EntityType.SKELETON, 1, 1, 1);
        skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        skeleton.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        WitherSkeleton wither = WitherTweaks.toWitherSkeleton(skeleton, helper.getLevel());
        helper.assertTrue(wither != null, "No wither skeleton was made");
        helper.assertTrue(wither.getMainHandItem().is(Items.BOW), "It should keep the bow");
        helper.assertTrue(wither.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET), "It should keep its armour");
        helper.assertTrue(wither.position().equals(skeleton.position()), "It should stand where the skeleton was");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fragmentsCraftASkull(GameTestHelper helper) {
        var level = helper.getLevel();
        var recipe = level.getRecipeManager().byKey(
                ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "wither_skeleton_skull_from_fragments"));
        helper.assertTrue(recipe.isPresent(), "No skull recipe");
        helper.assertTrue(recipe.get().value().getResultItem(level.registryAccess()).is(Items.WITHER_SKELETON_SKULL),
                "Fragments should craft a Wither Skeleton Skull");
        helper.succeed();
    }
}
