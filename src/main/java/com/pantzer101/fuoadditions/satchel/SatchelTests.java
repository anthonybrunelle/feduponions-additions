package com.pantzer101.fuoadditions.satchel;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for the Workstation Satchel. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class SatchelTests {

    private static ItemStack craft(GameTestHelper helper, ItemStack... items) {
        List<ItemStack> grid = new ArrayList<>(List.of(items));
        while (grid.size() < 9) grid.add(ItemStack.EMPTY);
        var level = helper.getLevel();
        CraftingInput input = CraftingInput.of(3, 3, grid);
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    /** A fresh fake player: a mock one fires join events that Curios can't sync to the test connection. */
    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "satchel_test"));
        player.getInventory().clearContent();
        player.getEnderChestInventory().clearContent();
        player.containerMenu = player.inventoryMenu;
        return player;
    }

    private static ItemStack fullSatchel() {
        ItemStack satchel = new ItemStack(WorkstationSatchel.SATCHEL.get());
        for (Station station : Station.values()) satchel = WorkstationSatchel.withStation(satchel, station);
        return satchel;
    }

    /** Sneak-using the satchel on a station block picks it up and packs it in; again on the same kind does nothing. */
    @GameTest(template = "empty")
    public static void sneakUsePacksStationBlock(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setShiftKeyDown(true);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(WorkstationSatchel.SATCHEL.get()));
        var table = new net.minecraft.core.BlockPos(1, 1, 1);
        helper.setBlock(table, net.minecraft.world.level.block.Blocks.CRAFTING_TABLE);

        var result = useOn(helper, player, table);
        helper.assertTrue(result.consumesAction(), "Packing should succeed, got " + result);
        helper.assertBlockNotPresent(net.minecraft.world.level.block.Blocks.CRAFTING_TABLE, table);
        var packed = WorkstationSatchel.stations(player.getMainHandItem());
        helper.assertTrue(packed.equals(java.util.EnumSet.of(Station.CRAFTING)), "The satchel should hold just a crafting table, got " + packed);

        helper.setBlock(table, net.minecraft.world.level.block.Blocks.CRAFTING_TABLE);
        helper.assertFalse(useOn(helper, player, table).consumesAction(), "A second crafting table shouldn't pack");
        helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.CRAFTING_TABLE, table);

        player.setShiftKeyDown(false);
        helper.setBlock(table.east(), net.minecraft.world.level.block.Blocks.ANVIL);
        helper.assertFalse(useOn(helper, player, table.east()).consumesAction(), "Without sneaking it shouldn't pack");
        helper.succeed();
    }

    private static net.minecraft.world.InteractionResult useOn(GameTestHelper helper, ServerPlayer player, net.minecraft.core.BlockPos relative) {
        var pos = helper.absolutePos(relative);
        var hit = new net.minecraft.world.phys.BlockHitResult(pos.getCenter(), net.minecraft.core.Direction.UP, pos, false);
        return player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
    }

    /** The base satchel is craftable and starts empty. */
    @GameTest(template = "empty")
    public static void baseSatchelIsEmpty(GameTestHelper helper) {
        ItemStack leather = new ItemStack(Items.LEATHER);
        ItemStack satchel = craft(helper, ItemStack.EMPTY, new ItemStack(Items.STRING), ItemStack.EMPTY,
                leather, new ItemStack(FedUpOnionsAdditions.SEA_METAL_INGOT.get()), leather,
                leather, leather, leather);
        helper.assertTrue(satchel.is(WorkstationSatchel.SATCHEL.get()), "Leather, string and a Sea Metal Ingot should make a satchel");
        helper.assertTrue(WorkstationSatchel.stations(satchel).isEmpty(), "A new satchel should have no stations");
        helper.succeed();
    }

    /** Crafting a satchel with a station block packs it in; duplicates, junk and two stations at once don't craft. */
    @GameTest(template = "empty")
    public static void craftingAddsStations(GameTestHelper helper) {
        ItemStack satchel = new ItemStack(WorkstationSatchel.SATCHEL.get());
        ItemStack withTable = craft(helper, satchel, new ItemStack(Items.CRAFTING_TABLE));
        helper.assertTrue(WorkstationSatchel.stations(withTable).contains(Station.CRAFTING), "A crafting table should pack in");

        ItemStack withAnvil = craft(helper, new ItemStack(Items.DAMAGED_ANVIL), ItemStack.EMPTY, withTable);
        helper.assertTrue(WorkstationSatchel.stations(withAnvil).containsAll(List.of(Station.CRAFTING, Station.ANVIL)),
                "Any anvil should pack in, keeping the earlier stations");

        helper.assertTrue(craft(helper, withTable, new ItemStack(Items.CRAFTING_TABLE)).isEmpty(), "A station can't be added twice");
        helper.assertTrue(craft(helper, satchel, new ItemStack(Items.DIRT)).isEmpty(), "Dirt isn't a station");
        helper.assertTrue(craft(helper, satchel, new ItemStack(Items.LOOM), new ItemStack(Items.GRINDSTONE)).isEmpty(),
                "One station at a time");
        helper.assertTrue(craft(helper, satchel, satchel.copy(), new ItemStack(Items.LOOM)).isEmpty(), "One satchel at a time");
        for (Station station : Station.values()) {
            var packed = WorkstationSatchel.stations(craft(helper, satchel, station.icon()));
            helper.assertTrue(packed.equals(java.util.EnumSet.of(station)), station.id() + " should pack in on its own, got " + packed);
        }
        helper.succeed();
    }

    /** Every station builds its own screen, and the anvil is Easy Anvils' when that's installed (vanilla otherwise). */
    @GameTest(template = "empty")
    public static void everyStationOpens(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        List<Class<?>> expected = List.of(CraftingMenu.class, AnvilMenu.class,
                SmithingMenu.class, StonecutterMenu.class, GrindstoneMenu.class, LoomMenu.class, CartographyTableMenu.class, ChestMenu.class, AbstractContainerMenu.class, AbstractContainerMenu.class);
        helper.assertTrue(SatchelMenus.easyAnvils(), "Easy Anvils should be loaded in the dev run");
        helper.assertTrue(Station.CHIPPED.available(), "Chipped should be loaded in the dev run");
        helper.assertTrue(Station.SAWMILL.available(), "Sawmill should be loaded in the dev run");
        for (Station station : Station.values()) {
            for (boolean easy : new boolean[] {true, false}) {
                AbstractContainerMenu menu = SatchelMenus.create(station, 1, player.getInventory(), player, easy);
                helper.assertTrue(expected.get(station.ordinal()).isInstance(menu), station.id() + " built " + menu.getClass().getName());
                helper.assertTrue(menu.stillValid(player), station.id() + " should stay open away from any block");
                if (station == Station.SAWMILL) {
                    helper.assertTrue(menu.getClass().getSuperclass().getName().equals("net.mehvahdjukaar.sawmill.SawmillMenu"),
                            "Sawmill should open its menu, got " + menu.getClass().getSuperclass().getName());
                }
                if (station == Station.CHIPPED) {
                    helper.assertTrue(menu.getClass().getName().equals("earth.terrarium.chipped.common.menus.WorkbenchMenu"),
                            "Chipped should open its workbench, got " + menu.getClass().getName());
                }
                if (station == Station.ANVIL) {
                    // Referenced by name so this class still loads without Easy Anvils
                    boolean isEasy = menu.getClass().getSuperclass().getName().equals("fuzs.easyanvils.world.inventory.ModAnvilMenu");
                    helper.assertTrue(isEasy == easy, "Anvil should be " + (easy ? "Easy Anvils'" : "vanilla") + ", got " + menu.getClass().getSuperclass().getName());
                }
                menu.removed(player);
            }
        }
        helper.succeed();
    }

    /** The ender chest station shows the player's own ender chest. */
    @GameTest(template = "empty")
    public static void enderChestIsThePlayers(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getEnderChestInventory().setItem(0, new ItemStack(Items.DIAMOND));
        AbstractContainerMenu menu = SatchelMenus.create(Station.ENDER_CHEST, 1, player.getInventory(), player, true);
        helper.assertTrue(menu.getSlot(0).getItem().is(Items.DIAMOND), "Should show the player's ender chest");
        helper.succeed();
    }

    /** The server doesn't trust the client's pick: no satchel with that station, no screen. Curios and inventory both count. */
    @GameTest(template = "empty")
    public static void needsTheStation(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.assertFalse(SatchelMenus.canOpen(player, Station.CRAFTING), "Opened without a satchel");
        player.getInventory().add(WorkstationSatchel.withStation(new ItemStack(WorkstationSatchel.SATCHEL.get()), Station.LOOM));
        helper.assertFalse(SatchelMenus.canOpen(player, Station.CRAFTING), "Opened a station the satchel doesn't have");
        helper.assertTrue(SatchelMenus.canOpen(player, Station.LOOM), "Should open the loom it has");
        player.getInventory().clearContent();
        var curios = top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).orElseThrow();
        var handler = curios.getStacksHandler("workstation_satchel").orElseThrow(() -> new AssertionError("No workstation_satchel Curios slot"));
        handler.getStacks().setStackInSlot(0, WorkstationSatchel.withStation(new ItemStack(WorkstationSatchel.SATCHEL.get()), Station.ANVIL));
        helper.assertTrue(SatchelMenus.canOpen(player, Station.ANVIL), "A satchel in its Curios slot should count");
        helper.assertTrue(WorkstationSatchel.wornInCurios(player), "Should see the worn satchel for the key");
        handler.getStacks().setStackInSlot(0, ItemStack.EMPTY);
        helper.succeed();
    }

    /** A station disabled in the server config can't be packed in or opened, but stays packed for when it's turned back on. */
    @GameTest(template = "empty")
    public static void disabledStationsAreHidden(GameTestHelper helper) {
        var setting = com.pantzer101.fuoadditions.ServerConfig.DISABLED_STATIONS;
        var before = List.copyOf(setting.get());
        ServerPlayer player = player(helper);
        ItemStack satchel = WorkstationSatchel.withStation(new ItemStack(WorkstationSatchel.SATCHEL.get()), Station.LOOM);
        player.getInventory().add(satchel.copy()); // add() empties the stack it's given
        try {
            setting.set(List.of("loom", "grindstone"));
            helper.assertFalse(SatchelMenus.canOpen(player, Station.LOOM), "A disabled station shouldn't open");
            helper.assertFalse(WorkstationSatchel.stations(satchel).contains(Station.LOOM), "A disabled station shouldn't show on the wheel");
            helper.assertTrue(craft(helper, satchel, new ItemStack(Items.GRINDSTONE)).isEmpty(), "A disabled station shouldn't pack in");
            ItemStack withTable = craft(helper, satchel, new ItemStack(Items.CRAFTING_TABLE));
            helper.assertTrue(WorkstationSatchel.hasPacked(withTable, Station.LOOM), "Adding a station shouldn't drop a disabled one");
        } finally {
            setting.set(before);
        }
        helper.assertTrue(SatchelMenus.canOpen(player, Station.LOOM), "Turned back on, the loom should open again");
        helper.succeed();
    }

    /** Items left in a station's slots go back to the player when it closes, for both anvils too. */
    @GameTest(template = "empty")
    public static void closingReturnsItems(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        for (Station station : List.of(Station.CRAFTING, Station.ANVIL, Station.GRINDSTONE, Station.STONECUTTER, Station.SAWMILL)) {
            for (boolean easy : new boolean[] {true, false}) {
                player.getInventory().clearContent();
                AbstractContainerMenu menu = SatchelMenus.create(station, 1, player.getInventory(), player, easy);
                player.containerMenu = menu;
                int slot = station == Station.CRAFTING ? 1 : 0;
                menu.getSlot(slot).set(new ItemStack(Items.COBBLESTONE, 5));
                menu.removed(player);
                helper.assertTrue(player.getInventory().countItem(Items.COBBLESTONE) == 5,
                        station.id() + (easy ? "" : " (vanilla)") + " lost its items: " + player.getInventory().countItem(Items.COBBLESTONE));
                player.containerMenu = player.inventoryMenu;
            }
        }
        helper.succeed();
    }
}
