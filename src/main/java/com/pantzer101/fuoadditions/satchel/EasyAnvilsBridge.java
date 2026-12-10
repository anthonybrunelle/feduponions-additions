package com.pantzer101.fuoadditions.satchel;

import fuzs.easyanvils.handler.BlockConversionHandler;
import fuzs.easyanvils.world.inventory.ModAnvilMenu;
import fuzs.easyanvils.world.level.block.entity.AnvilBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.block.Blocks;

/**
 * Easy Anvils' anvil screen without an anvil block. Only loaded when Easy Anvils is installed.
 *
 * <p>Easy Anvils keeps the anvil's items in its block entity, so this gives the menu a throwaway one that isn't in
 * the world, and hands the items back to the player when the screen closes (a real anvil would keep them).
 */
final class EasyAnvilsBridge {
    private EasyAnvilsBridge() {}

    static AbstractContainerMenu create(int id, Inventory inventory, Player player, ContainerLevelAccess access) {
        return new ModAnvilMenu(id, inventory, new PortableAnvil(player.blockPosition()), access) {
            @Override
            public boolean stillValid(Player p) {
                return true;
            }

            @Override
            public void removed(Player p) {
                super.removed(p);
                clearContainer(p, inputSlots);
            }
        };
    }

    /** An anvil block entity that lives only as long as the open screen. */
    private static final class PortableAnvil extends AnvilBlockEntity {
        PortableAnvil(BlockPos pos) {
            super(pos, BlockConversionHandler.convertFromVanillaBlock(Blocks.ANVIL.defaultBlockState()));
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }
}
