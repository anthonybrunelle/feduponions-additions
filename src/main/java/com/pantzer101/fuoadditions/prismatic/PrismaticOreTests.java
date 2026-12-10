package com.pantzer101.fuoadditions.prismatic;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.pantzer101.fuoadditions.ServerConfig;
import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for Prismatic Ore drops. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class PrismaticOreTests {
    private static final int ROLLS = 300;

    private static List<ItemStack> mine(GameTestHelper helper, Block ore, ItemStack tool) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockState state = ore.defaultBlockState();
        return Block.getDrops(state, level, pos, null, null, tool);
    }

    private static Map<String, Integer> tally(GameTestHelper helper, Block ore, ItemStack tool) {
        Map<String, Integer> counts = new TreeMap<>();
        for (int i = 0; i < ROLLS; i++) {
            List<ItemStack> drops = mine(helper, ore, tool);
            if (drops.isEmpty()) {
                helper.fail("A roll with " + tool.getHoverName().getString() + " dropped nothing");
            }
            for (ItemStack drop : drops) {
                counts.merge(BuiltInRegistries.ITEM.getKey(drop.getItem()).toString(), drop.getCount(), Integer::sum);
            }
        }
        return counts;
    }

    @GameTest(template = "empty")
    public static void diamondPickaxeDropsRandomOres(GameTestHelper helper) {
        Map<String, Integer> counts = tally(helper, FedUpOnionsAdditions.DEEPSLATE_PRISMATIC_ORE.get(), new ItemStack(Items.DIAMOND_PICKAXE));
        FedUpOnionsAdditions.LOGGER.info("Prismatic Ore, diamond pickaxe, {} rolls: {}", ROLLS, counts);
        helper.assertTrue(counts.size() >= 5, "Expected at least 5 different drops, got " + counts.keySet());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ironPickaxeNeverRollsNetherite(GameTestHelper helper) {
        // Ancient debris needs a diamond pickaxe, so an iron pickaxe must never roll it
        Map<String, Integer> counts = tally(helper, FedUpOnionsAdditions.NETHERRACK_PRISMATIC_ORE.get(), new ItemStack(Items.IRON_PICKAXE));
        FedUpOnionsAdditions.LOGGER.info("Prismatic Ore, iron pickaxe, {} rolls: {}", ROLLS, counts);
        helper.assertFalse(counts.containsKey("minecraft:ancient_debris"), "Iron pickaxe rolled ancient debris");
        helper.assertFalse(counts.containsKey("minecraft:netherite_scrap"), "Iron pickaxe rolled netherite scrap");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void configBlocklistRemovesOres(GameTestHelper helper) {
        List<? extends String> original = ServerConfig.PRISMATIC_BLOCKLIST.get();
        try {
            // One block ID and one tag, to test both forms
            ServerConfig.PRISMATIC_BLOCKLIST.set(List.of("minecraft:coal_ore", "minecraft:deepslate_coal_ore", "#c:ores/diamond"));
            PrismaticOreData.clear();
            Map<String, Integer> counts = tally(helper, FedUpOnionsAdditions.DEEPSLATE_PRISMATIC_ORE.get(), new ItemStack(Items.DIAMOND_PICKAXE));
            FedUpOnionsAdditions.LOGGER.info("Prismatic Ore, coal and diamond blocked, {} rolls: {}", ROLLS, counts);
            helper.assertFalse(counts.containsKey("minecraft:coal"), "Blocked coal ore still dropped");
            helper.assertFalse(counts.containsKey("minecraft:diamond"), "Blocked diamond ore still dropped");
        } finally {
            ServerConfig.PRISMATIC_BLOCKLIST.set(original);
            PrismaticOreData.clear();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void silkTouchKeepsTheOre(GameTestHelper helper) {
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        List<ItemStack> drops = mine(helper, FedUpOnionsAdditions.END_STONE_PRISMATIC_ORE.get(), pick);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(FedUpOnionsAdditions.END_STONE_PRISMATIC_ORE_ITEM.get()),
                "Silk Touch should drop End Stone Prismatic Ore, got " + drops);
        helper.succeed();
    }
}
