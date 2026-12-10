package com.pantzer101.fuoadditions.fileserver;

import com.pantzer101.fuoadditions.ServerConfig;

import java.util.List;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/**
 * The File Server as an item. A used server's tooltip shows its folder name, drives and server ID;
 * a fresh one shows nothing extra.
 */
public class FileServerItem extends BlockItem {
    public FileServerItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        // A fresh server has nothing to show, like a new CC computer
        if (!stack.has(FedUpOnionsAdditions.FILE_SERVER_ID.get()) && !stack.has(FedUpOnionsAdditions.FILE_SERVER_DRIVES.get())
                && !stack.has(FedUpOnionsAdditions.FILE_SERVER_NAME.get())) {
            return;
        }
        String name = stack.getOrDefault(FedUpOnionsAdditions.FILE_SERVER_NAME.get(), FileServerBlockEntity.DEFAULT_NAME);
        int drives = stack.getOrDefault(FedUpOnionsAdditions.FILE_SERVER_DRIVES.get(), 0);
        tooltip.add(Component.translatable("tooltip.fuoadditions.file_server.folder", "/" + name).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.fuoadditions.file_server.drives", drives, FileServerBlockEntity.MAX_DRIVES,
                FileServerBlock.megabytes(drives * ServerConfig.bytesPerDrive())).withStyle(ChatFormatting.GRAY));
        Integer id = stack.get(FedUpOnionsAdditions.FILE_SERVER_ID.get());
        if (id != null) {
            tooltip.add(Component.translatable("tooltip.fuoadditions.file_server.id", id).withStyle(ChatFormatting.GRAY));
        }
    }
}
