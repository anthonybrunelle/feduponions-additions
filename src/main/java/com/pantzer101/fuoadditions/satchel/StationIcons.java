package com.pantzer101.fuoadditions.satchel;

import java.util.List;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

/** The satchel's tooltip: its stations as a row of icons, like a bundle shows its items. */
public record StationIcons(List<ItemStack> icons) implements TooltipComponent {
    private static final int PER_ROW = 6;
    private static final int SIZE = 18;

    /** Client side: draws the icons. Registered in FedUpOnionsAdditionsClient. */
    public record Client(StationIcons data) implements ClientTooltipComponent {
        @Override
        public int getHeight() {
            return rows() * SIZE + 2;
        }

        @Override
        public int getWidth(Font font) {
            return Math.min(data.icons.size(), PER_ROW) * SIZE;
        }

        private int rows() {
            return (data.icons.size() + PER_ROW - 1) / PER_ROW;
        }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
            for (int i = 0; i < data.icons.size(); i++) {
                graphics.renderItem(data.icons.get(i), x + (i % PER_ROW) * SIZE + 1, y + (i / PER_ROW) * SIZE + 1);
            }
        }
    }
}
