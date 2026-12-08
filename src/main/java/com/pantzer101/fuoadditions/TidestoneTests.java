package com.pantzer101.fuoadditions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for Tidestone world generation. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class TidestoneTests {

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
