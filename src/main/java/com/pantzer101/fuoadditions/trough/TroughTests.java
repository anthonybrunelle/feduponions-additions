package com.pantzer101.fuoadditions.trough;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for the Feeding Trough. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class TroughTests {
    private static final BlockPos TROUGH = new BlockPos(2, 1, 2);

    private static FeedingTroughBlockEntity placeTrough(GameTestHelper helper, ItemStack... food) {
        helper.setBlock(TROUGH, FedUpOnionsAdditions.FEEDING_TROUGH.get());
        var trough = (FeedingTroughBlockEntity) helper.getBlockEntity(TROUGH);
        for (int i = 0; i < food.length; i++) trough.food().setItem(i, food[i]);
        return trough;
    }

    private static Cow cow(GameTestHelper helper, int x, int z) {
        Cow cow = helper.spawn(EntityType.COW, x, 1, z);
        cow.setNoAi(true); // stay put
        return cow;
    }

    /** Two cows nearby eat a wheat each and fall in love; food they don't eat is left alone. */
    @GameTest(template = "empty_large")
    public static void troughBreedsPairs(GameTestHelper helper) {
        var trough = placeTrough(helper, new ItemStack(Items.WHEAT_SEEDS, 5), new ItemStack(Items.WHEAT, 3));
        Cow a = cow(helper, 4, 2), b = cow(helper, 2, 5);
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(TROUGH), null) != null,
                "Hoppers can't reach the trough's food");
        helper.succeedWhen(() -> {
            helper.assertTrue(a.isInLove() && b.isInLove(), "The cows didn't fall in love");
            helper.assertTrue(trough.food().countItem(Items.WHEAT) == 1, "Expected 1 wheat left, found " + trough.food().countItem(Items.WHEAT));
            helper.assertTrue(trough.food().countItem(Items.WHEAT_SEEDS) == 5, "Cows shouldn't eat seeds");
        });
    }

    /** A lone animal has no partner, so the trough doesn't waste food on it. */
    @GameTest(template = "empty_large")
    public static void troughSkipsLoneAnimals(GameTestHelper helper) {
        var trough = placeTrough(helper, new ItemStack(Items.WHEAT, 3));
        Cow lone = cow(helper, 4, 2);
        helper.runAfterDelay(60, () -> {
            helper.assertFalse(lone.isInLove(), "A lone cow shouldn't be fed");
            helper.assertTrue(trough.food().countItem(Items.WHEAT) == 3, "Wheat was used on a lone cow");
            helper.succeed();
        });
    }
}
