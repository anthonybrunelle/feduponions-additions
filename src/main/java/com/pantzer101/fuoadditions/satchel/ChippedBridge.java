package com.pantzer101.fuoadditions.satchel;

import earth.terrarium.chipped.common.menus.WorkbenchMenu;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Chipped's workbench. Only loaded when Chipped is installed. It works on the stack in your inventory and has no
 * slots of its own or tie to a block, so the menu works as-is.
 */
final class ChippedBridge {
    private ChippedBridge() {}

    static AbstractContainerMenu create(int id, Inventory inventory) {
        return new WorkbenchMenu(id, inventory);
    }
}
