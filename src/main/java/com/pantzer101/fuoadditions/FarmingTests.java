package com.pantzer101.fuoadditions;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for farming tweaks. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class FarmingTests {
    private static final BlockPos FARMLAND = new BlockPos(1, 1, 1);

    /** A zombie landing from 10 blocks up would always trample farmland in vanilla. */
    @GameTest(template = "empty")
    public static void farmlandCannotBeTrampled(GameTestHelper helper) {
        helper.setBlock(FARMLAND, Blocks.FARMLAND);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, FARMLAND.above());
        BlockPos pos = helper.absolutePos(FARMLAND);
        Blocks.FARMLAND.fallOn(helper.getLevel(), helper.getLevel().getBlockState(pos), pos, zombie, 10f);
        helper.assertBlockPresent(Blocks.FARMLAND, FARMLAND);
        helper.succeed();
    }
}
