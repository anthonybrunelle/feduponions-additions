package com.pantzer101.fuoadditions.crate;

import java.util.List;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for the Storage Crate. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class CrateTests {
    private static final BlockPos CRATE = new BlockPos(1, 1, 1);

    private static StorageCrateBlockEntity placeCrate(GameTestHelper helper) {
        helper.setBlock(CRATE, FedUpOnionsAdditions.STORAGE_CRATE.get());
        return (StorageCrateBlockEntity) helper.getBlockEntity(CRATE);
    }

    /** Sorting (middle-click) merges split stacks and packs slots in item order, with no items lost. */
    @GameTest(template = "empty")
    public static void sortMergesAndOrders(GameTestHelper helper) {
        var crate = placeCrate(helper);
        CrateItemHandler items = crate.items();
        items.setStackInSlot(5, new ItemStack(Items.STONE, 300));
        items.setStackInSlot(9, new ItemStack(Items.DIRT, 200));
        items.setStackInSlot(20, new ItemStack(Items.STONE, 900)); // 1200 stone: one full slot of 1024 + 176
        items.setStackInSlot(40, new ItemStack(Items.DIAMOND, 7));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var menu = new StorageCrateMenu(0, player.getInventory(), crate);
        helper.assertTrue(menu.clickMenuButton(player, StorageCrateMenu.SORT_BUTTON), "The sort button wasn't handled");

        var order = java.util.stream.IntStream.range(0, 5).mapToObj(items::getStackInSlot)
                .map(s -> s.getCount() + " " + s.getItem()).toList();
        // A–Z by name: Diamond, Dirt, Stone (fullest first)
        helper.assertTrue(order.equals(List.of("7 minecraft:diamond", "200 minecraft:dirt", "1024 minecraft:stone",
                "176 minecraft:stone", "0 minecraft:air")), "Unexpected order after sorting: " + order);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void slotsHold1024Or16(GameTestHelper helper) {
        CrateItemHandler items = placeCrate(helper).items();
        ItemStack left = items.insertItem(0, new ItemStack(Items.DIRT, 2000), false);
        helper.assertTrue(items.getStackInSlot(0).getCount() == 1024, "Dirt should fill a slot to 1024");
        helper.assertTrue(left.getCount() == 976, "The rest should be left over, got " + left.getCount());
        for (int i = 0; i < 20; i++) items.insertItem(1, new ItemStack(Items.IRON_SWORD), false);
        helper.assertTrue(items.getStackInSlot(1).getCount() == 16, "Swords should stack to 16, got " + items.getStackInSlot(1).getCount());
        items.insertItem(2, new ItemStack(Items.ENDER_PEARL, 16 * 20), false);
        helper.assertTrue(items.getStackInSlot(2).getCount() == 256, "Pearls should stack to 256, got " + items.getStackInSlot(2).getCount());
        helper.assertTrue(items.extractItem(0, 1024, false).getCount() == 64, "Taking out gives one normal stack at a time");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bigStacksSaveAndLoad(GameTestHelper helper) {
        StorageCrateBlockEntity crate = placeCrate(helper);
        crate.items().setStackInSlot(7, new ItemStack(Items.COBBLESTONE, 1024));
        var registries = helper.getLevel().registryAccess();
        CompoundTag tag = crate.saveWithoutMetadata(registries);
        StorageCrateBlockEntity copy = new StorageCrateBlockEntity(crate.getBlockPos(), crate.getBlockState());
        copy.loadWithComponents(tag, registries);
        ItemStack loaded = copy.items().getStackInSlot(7);
        helper.assertTrue(loaded.is(Items.COBBLESTONE) && loaded.getCount() == 1024, "Expected 1024 cobblestone, got " + loaded);
        helper.succeed();
    }

    /** Under the safety limit: breaking spills everything in normal-sized stacks. */
    @GameTest(template = "empty")
    public static void breakingSpillsContents(GameTestHelper helper) {
        StorageCrateBlockEntity crate = placeCrate(helper);
        crate.items().setStackInSlot(0, new ItemStack(Items.DIRT, 1024));     // 16 stacks
        crate.items().setStackInSlot(5, new ItemStack(Items.IRON_SWORD, 16)); // 16 unstackables
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertFalse(breakIsBlocked(helper, player), "Breaking should work under the limit");
        helper.getLevel().destroyBlock(helper.absolutePos(CRATE), true);

        int dirt = 0, swords = 0, biggest = 0;
        for (ItemEntity drop : drops(helper)) {
            ItemStack stack = drop.getItem();
            if (stack.is(Items.DIRT)) dirt += stack.getCount();
            if (stack.is(Items.IRON_SWORD)) swords += stack.getCount();
            biggest = Math.max(biggest, stack.getCount());
        }
        helper.assertTrue(dirt == 1024 && swords == 16, "Expected 1024 dirt and 16 swords, got " + dirt + " and " + swords);
        helper.assertTrue(biggest <= 64, "Drops should be normal-sized stacks, biggest was " + biggest);
        helper.succeed();
    }

    /** Over the safety limit: breaking is blocked unless the player sneaks. */
    @GameTest(template = "empty")
    public static void overfullCrateNeedsSneakToBreak(GameTestHelper helper) {
        StorageCrateBlockEntity crate = placeCrate(helper);
        for (int i = 0; i < 4; i++) crate.items().setStackInSlot(i, new ItemStack(Items.DIRT, 1024)); // 64 stacks
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(breakIsBlocked(helper, player), "Breaking 64 stacks' worth should be blocked");
        player.setShiftKeyDown(true);
        helper.assertFalse(breakIsBlocked(helper, player), "Sneaking should bypass the limit");
        helper.succeed();
    }

    /** Fires the same event the game fires when a player finishes breaking a block. */
    private static boolean breakIsBlocked(GameTestHelper helper, Player player) {
        BlockPos pos = helper.absolutePos(CRATE);
        var event = new BlockEvent.BreakEvent(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), player);
        return NeoForge.EVENT_BUS.post(event).isCanceled();
    }

    @GameTest(template = "empty")
    public static void safetyLimitCountsUnstackables(GameTestHelper helper) {
        StorageCrateBlockEntity crate = placeCrate(helper);
        for (int i = 0; i < 12; i++) crate.items().setStackInSlot(i, new ItemStack(Items.IRON_SWORD, 16)); // 192
        helper.assertFalse(crate.tooFullToBreakSafely(), "192 swords is under the limit");
        crate.items().setStackInSlot(12, new ItemStack(Items.IRON_SWORD, 8)); // 200
        helper.assertTrue(crate.tooFullToBreakSafely(), "200 swords should hit the limit");
        helper.succeed();
    }

    private static List<ItemEntity> drops(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CRATE)).inflate(3));
    }

    @GameTest(template = "empty")
    public static void menuNeverHandsOutOversizedStacks(GameTestHelper helper) {
        StorageCrateBlockEntity crate = placeCrate(helper);
        crate.items().setStackInSlot(0, new ItemStack(Items.DIRT, 1024));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        StorageCrateMenu menu = new StorageCrateMenu(1, player.getInventory(), crate);

        // Number key 1 on the crate slot: one normal stack goes to the hotbar
        menu.clicked(0, 0, ClickType.SWAP, player);
        helper.assertTrue(player.getInventory().getItem(0).getCount() == 64, "Hotbar should get 64 dirt");
        helper.assertTrue(crate.items().getStackInSlot(0).getCount() == 960, "Crate should keep 960 dirt");

        // Clicking with a different item doesn't swap the whole slot onto the cursor
        menu.setCarried(new ItemStack(Items.STONE, 5));
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(Items.STONE), "Cursor should still hold the stone");
        menu.setCarried(ItemStack.EMPTY);

        // Picking up takes one normal stack
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertTrue(menu.getCarried().getCount() == 64, "Cursor should get 64 dirt, got " + menu.getCarried().getCount());
        menu.setCarried(ItemStack.EMPTY);

        // Shift-clicking the hotbar dirt back in merges it into the crate stack
        menu.clicked(CrateItemHandler.SLOTS + 27, 0, ClickType.QUICK_MOVE, player);
        helper.assertTrue(player.getInventory().getItem(0).isEmpty(), "Hotbar dirt should have moved into the crate");
        helper.assertTrue(crate.items().getStackInSlot(0).getCount() == 960, "Crate should have 960 dirt again");

        // Shift-clicking out of the crate moves one stack, not all 960
        menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
        helper.assertTrue(crate.items().getStackInSlot(0).getCount() == 896, "Shift-click should take 64, crate has "
                + crate.items().getStackInSlot(0).getCount());
        int inInventory = player.getInventory().countItem(Items.DIRT);
        helper.assertTrue(inInventory == 64, "Player should have 64 dirt, has " + inInventory);
        helper.succeed();
    }
}
