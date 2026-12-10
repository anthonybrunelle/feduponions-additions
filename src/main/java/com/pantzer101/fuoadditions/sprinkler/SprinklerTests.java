package com.pantzer101.fuoadditions.sprinkler;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for the Sprinkler. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class SprinklerTests {
    private static final BlockPos SPRINKLER = new BlockPos(1, 1, 1);
    private static final BlockPos FARMLAND = new BlockPos(0, 1, 1);

    /** Sprinkler next to dry farmland with wheat on it (so the farmland doesn't turn back into dirt). */
    private static SprinklerBlockEntity setUp(GameTestHelper helper, int water) {
        helper.setBlock(FARMLAND, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 0));
        helper.setBlock(FARMLAND.above(), Blocks.WHEAT);
        helper.setBlock(SPRINKLER, FedUpOnionsAdditions.SPRINKLER.get());
        SprinklerBlockEntity sprinkler = (SprinklerBlockEntity) helper.getBlockEntity(SPRINKLER);
        if (water > 0) {
            sprinkler.tank.fill(new FluidStack(Fluids.WATER, water), IFluidHandler.FluidAction.EXECUTE);
        }
        return sprinkler;
    }

    @GameTest(template = "empty")
    public static void watersFarmland(GameTestHelper helper) {
        SprinklerBlockEntity sprinkler = setUp(helper, 1000);
        helper.succeedWhen(() -> {
            helper.assertBlockProperty(FARMLAND, FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE);
            helper.assertTrue(sprinkler.tank.getFluidAmount() < 1000, "Spraying should use water");
        });
    }

    @GameTest(template = "empty")
    public static void farmlandStaysWetBetweenSprays(GameTestHelper helper) {
        SprinklerBlockEntity sprinkler = setUp(helper, 1000);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(sprinkler.isWateringArea(), "Sprinkler should hold a farmland water ticket while running");
            // Random ticks are what dry farmland out; force plenty of them
            BlockPos farmland = helper.absolutePos(FARMLAND);
            for (int i = 0; i < 50; i++) {
                helper.getLevel().getBlockState(farmland).randomTick(helper.getLevel(), farmland, helper.getLevel().random);
            }
            helper.assertBlockProperty(FARMLAND, FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void doesNothingWithoutWater(GameTestHelper helper) {
        setUp(helper, 0);
        helper.runAfterDelay(60, () -> {
            helper.assertBlockProperty(FARMLAND, FarmBlock.MOISTURE, 0);
            helper.succeed();
        });
    }

    /** The status shown on click: running, off by redstone, or out of water. */
    @GameTest(template = "empty")
    public static void reportsStatus(GameTestHelper helper) {
        SprinklerBlockEntity sprinkler = setUp(helper, 1000);
        helper.assertTrue(sprinkler.status() == SprinklerBlockEntity.Status.RUNNING, "Should be running with water");
        sprinkler.tank.drain(1000, IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(sprinkler.status() == SprinklerBlockEntity.Status.DRY, "Should be dry without water");
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.REDSTONE_BLOCK);
        helper.assertTrue(sprinkler.status() == SprinklerBlockEntity.Status.POWERED, "Should be off with redstone");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void redstoneTurnsItOff(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.REDSTONE_BLOCK);
        SprinklerBlockEntity sprinkler = setUp(helper, 1000);
        helper.runAfterDelay(60, () -> {
            helper.assertBlockProperty(FARMLAND, FarmBlock.MOISTURE, 0);
            helper.assertTrue(sprinkler.tank.getFluidAmount() == 1000, "A powered Sprinkler shouldn't use water");
            helper.assertFalse(sprinkler.isWateringArea(), "A powered Sprinkler shouldn't keep farmland wet");
            helper.succeed();
        });
    }
}
