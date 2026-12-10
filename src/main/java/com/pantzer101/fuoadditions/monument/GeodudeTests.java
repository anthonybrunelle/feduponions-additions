package com.pantzer101.fuoadditions.monument;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for the Geodude monument. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class GeodudeTests {

    /** The statue is symmetric, has its face, and fits in the area a feature may build in. */
    @GameTest(template = "empty")
    public static void shapeIsWhole(GameTestHelper helper) {
        var shape = GeodudeFeature.shape();
        for (var entry : shape.entrySet()) {
            BlockPos pos = entry.getKey();
            helper.assertTrue(Math.abs(pos.getX()) <= 16 && Math.abs(pos.getZ()) <= 16, "Block too far out: " + pos);
            helper.assertTrue(pos.getY() >= -1, "Block below the ground: " + pos);
            if (entry.getValue() == GeodudeFeature.Part.BODY) {
                helper.assertTrue(shape.containsKey(new BlockPos(-pos.getX(), pos.getY(), pos.getZ())), "Body isn't symmetric at " + pos);
            }
        }
        long eyes = shape.values().stream().filter(p -> p == GeodudeFeature.Part.EYE || p == GeodudeFeature.Part.GLINT).count();
        long brows = shape.values().stream().filter(p -> p == GeodudeFeature.Part.BROW).count();
        long mouth = shape.values().stream().filter(p -> p == GeodudeFeature.Part.MOUTH).count();
        helper.assertTrue(eyes == 8 && brows == 8 && mouth == 9, "Face parts: eyes " + eyes + ", brows " + brows + ", mouth " + mouth);
        // Both fists are up high
        helper.assertTrue(shape.containsKey(new BlockPos(10, GeodudeFeature.BODY_Y + 7, 1))
                && shape.containsKey(new BlockPos(-10, GeodudeFeature.BODY_Y + 7, 1)), "Missing a fist");

        var registries = helper.getLevel().registryAccess();
        var id = ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "geodude");
        helper.assertTrue(registries.registryOrThrow(Registries.CONFIGURED_FEATURE).containsKey(id), "Configured feature missing");
        helper.assertTrue(registries.registryOrThrow(Registries.PLACED_FEATURE).containsKey(id), "Placed feature missing");
        helper.succeed();
    }

    /** Coming within ~24 blocks of a statue counts as finding it. */
    @GameTest(template = "empty")
    public static void findingNeedsToBeClose(GameTestHelper helper) {
        var spots = new GeodudeSpots();
        spots.remember(new BlockPos(100, 70, 100));
        helper.assertTrue(spots.isNear(new BlockPos(110, 72, 115)), "Close by should count");
        helper.assertFalse(spots.isNear(new BlockPos(140, 70, 100)), "40 blocks away shouldn't count");
        helper.succeed();
    }
}
