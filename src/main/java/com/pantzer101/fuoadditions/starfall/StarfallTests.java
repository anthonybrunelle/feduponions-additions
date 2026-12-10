package com.pantzer101.fuoadditions.starfall;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for the Starfall Bow. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class StarfallTests {

    /** Stars hurt mobs where they land, but never the shooter. */
    @GameTest(template = "empty_large", timeoutTicks = 160)
    public static void starShowerHurtsMobsButNotTheShooter(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(8, 0, 8))) helper.setBlock(pos, Blocks.STONE);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 1, 4));
        Villager shooter = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(5, 1, 4));
        float pigHealth = pig.getHealth();
        float shooterHealth = shooter.getHealth();

        Vec3 center = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 4)));
        StarShower.call(helper.getLevel(), center, shooter);

        helper.runAfterDelay(StarShower.LIFE + 25, () -> {
            helper.assertTrue(pig.getHealth() < pigHealth || !pig.isAlive(), "The pig under the comet should be hurt");
            helper.assertTrue(shooter.getHealth() == shooterHealth, "The shooter should never be hurt by their own stars");
            helper.assertTrue(helper.getLevel().getEntities(FedUpOnionsAdditions.FALLING_STAR.get(), e -> true).isEmpty(),
                    "Every star should have landed by now");
            helper.assertTrue(helper.getLevel().getEntities(FedUpOnionsAdditions.STAR_SHOWER.get(), e -> true).isEmpty(),
                    "The shower should have ended");
            helper.assertBlockPresent(Blocks.STONE, new BlockPos(4, 0, 4)); // no block damage
            helper.succeed();
        });
    }

    /** The recharge shows in the action bar, not the durability bar. */
    @GameTest(template = "empty")
    public static void rechargeDoesNotUseTheDurabilityBar(GameTestHelper helper) {
        ItemStack bow = new ItemStack(FedUpOnionsAdditions.STARFALL_BOW.get());
        bow.set(FedUpOnionsAdditions.STARFALL_COOLDOWN.get(), com.pantzer101.fuoadditions.ServerConfig.showerCooldownTicks() / 2);
        helper.assertFalse(bow.isBarVisible(), "An undamaged bow shouldn't show a bar while recharging");
        String message = StarfallBowItem.rechargeMessage(com.pantzer101.fuoadditions.ServerConfig.showerCooldownTicks() / 2).getString();
        helper.assertTrue(message.contains("■■■■■") && message.endsWith("5s"), "Half recharged should show half the squares: " + message);
        helper.succeed();
    }
}
