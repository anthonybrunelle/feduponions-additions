package com.pantzer101.fuoadditions.satchel;

import com.pantzer101.fuoadditions.ServerConfig;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.neoforged.fml.ModList;

/**
 * Opens a station from a Workstation Satchel. These are the vanilla menus, with two fixes for having no block:
 * they don't close for being too far from one, and they still hand the player's items back when closed (vanilla does
 * that at the block's position, so the access points at the player). The anvil opens Easy Anvils' screen when it's
 * installed.
 */
public final class SatchelMenus {
    private SatchelMenus() {}

    /** Opens the station if the player carries a satchel holding it. Called from the client's pick. */
    public static void open(ServerPlayer player, Station station) {
        if (!canOpen(player, station)) return;
        if (station == Station.ENDER_CHEST) {
            player.getEnderChestInventory().setActiveChest(null); // not tied to an ender chest block
        }
        // The empty extra data matches how Sawmill opens its own menu; the other stations ignore it
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> create(station, id, inventory, p, easyAnvils()), station.title()),
                extraData -> {});
    }

    /** The server doesn't trust the client's pick: the player must carry a satchel holding that station. */
    static boolean canOpen(Player player, Station station) {
        return WorkstationSatchel.carried(player).contains(station);
    }

    /** Easy Anvils is installed and the server config wants its screen. */
    static boolean easyAnvils() {
        return ModList.get().isLoaded("easyanvils") && ServerConfig.USE_EASY_ANVILS.get();
    }

    static AbstractContainerMenu create(Station station, int id, Inventory inventory, Player player, boolean easyAnvils) {
        ContainerLevelAccess access = ContainerLevelAccess.create(player.level(), player.blockPosition());
        return switch (station) {
            case CRAFTING -> new CraftingMenu(id, inventory, access) {
                @Override
                public boolean stillValid(Player p) {
                    return true;
                }
            };
            case ANVIL -> easyAnvils ? EasyAnvilsBridge.create(id, inventory, player, access) : new AnvilMenu(id, inventory, access) {
                @Override
                public boolean stillValid(Player p) {
                    return true;
                }
            };
            case SMITHING -> new SmithingMenu(id, inventory, access) {
                @Override
                public boolean stillValid(Player p) {
                    return true;
                }
            };
            case STONECUTTER -> new StonecutterMenu(id, inventory, access) {
                @Override
                public boolean stillValid(Player p) {
                    return true;
                }
            };
            case GRINDSTONE -> new GrindstoneMenu(id, inventory, access) {
                @Override
                public boolean stillValid(Player p) {
                    return true;
                }
            };
            case LOOM -> new LoomMenu(id, inventory, access) {
                @Override
                public boolean stillValid(Player p) {
                    return true;
                }
            };
            case CARTOGRAPHY -> new CartographyTableMenu(id, inventory, access) {
                @Override
                public boolean stillValid(Player p) {
                    return true;
                }
            };
            case ENDER_CHEST -> ChestMenu.threeRows(id, inventory, player.getEnderChestInventory());
            case CHIPPED -> ChippedBridge.create(id, inventory);
            case SAWMILL -> SawmillBridge.create(id, inventory, access);
        };
    }
}
