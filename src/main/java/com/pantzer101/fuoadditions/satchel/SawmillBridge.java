package com.pantzer101.fuoadditions.satchel;

import net.mehvahdjukaar.sawmill.SawmillMenu;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;

/** Universal Sawmill's menu without a sawmill block. Only loaded when Sawmill is installed. */
final class SawmillBridge {
    private SawmillBridge() {}

    static AbstractContainerMenu create(int id, Inventory inventory, ContainerLevelAccess access) {
        // The access points at the player, so closing it hands the input log back like the vanilla stations
        return new SawmillMenu(id, inventory, access) {
            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        };
    }
}
