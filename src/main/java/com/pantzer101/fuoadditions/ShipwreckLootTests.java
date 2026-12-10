package com.pantzer101.fuoadditions;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for the extra loot in vanilla shipwrecks. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class ShipwreckLootTests {

    /** Every item the chest gave over many rolls (rolled like a real chest, so loot modifiers apply). */
    private static Set<Item> rollMany(GameTestHelper helper, String vanillaTable, int times) {
        var level = helper.getLevel();
        var table = level.getServer().reloadableRegistries().getLootTable(
                ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace(vanillaTable)));
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO))
                .create(LootContextParamSets.CHEST);
        Set<Item> seen = new HashSet<>();
        for (int i = 0; i < times; i++) {
            for (ItemStack stack : table.getRandomItems(params)) seen.add(stack.getItem());
        }
        return seen;
    }

    @GameTest(template = "empty")
    public static void treasureChestsHaveSeaLoot(GameTestHelper helper) {
        Set<Item> seen = rollMany(helper, "chests/shipwreck_treasure", 300);
        for (Item item : new Item[] { FedUpOnionsAdditions.SEA_METAL_INGOT.get(), FedUpOnionsAdditions.SEA_METAL_NUGGET.get(),
                FedUpOnionsAdditions.RAW_SEA_METAL.get(), FedUpOnionsAdditions.SEA_GLASS_SHARD.get(), FedUpOnionsAdditions.TIDESTAR_NUGGET.get() }) {
            helper.assertTrue(seen.contains(item), "300 shipwreck treasure chests never had " + item);
        }
        helper.assertTrue(seen.contains(net.minecraft.world.item.Items.IRON_INGOT), "The vanilla loot should still be there");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void supplyChestsHaveSeaLoot(GameTestHelper helper) {
        Set<Item> seen = rollMany(helper, "chests/shipwreck_supply", 300);
        for (Item item : new Item[] { FedUpOnionsAdditions.SEA_GLASS_SHARD.get(), FedUpOnionsAdditions.RAW_SEA_METAL.get(),
                FedUpOnionsAdditions.SEA_METAL_NUGGET.get() }) {
            helper.assertTrue(seen.contains(item), "300 shipwreck supply chests never had " + item);
        }
        helper.succeed();
    }
}
