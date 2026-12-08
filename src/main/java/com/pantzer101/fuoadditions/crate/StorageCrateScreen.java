package com.pantzer101.fuoadditions.crate;

import javax.annotation.Nullable;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The Storage Crate screen: the double chest background, with counts over 999 drawn smaller to fit. */
public class StorageCrateScreen extends AbstractContainerScreen<StorageCrateMenu> {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final int ROWS = StorageCrateMenu.ROWS;

    public StorageCrateScreen(StorageCrateMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 114 + ROWS * 18;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        graphics.blit(BACKGROUND, x, y, 0, 0, imageWidth, ROWS * 18 + 17);
        graphics.blit(BACKGROUND, x, y + ROWS * 18 + 17, 0, 126, imageWidth, 96);
    }

    @Override
    protected void renderSlotContents(GuiGraphics graphics, ItemStack stack, Slot slot, @Nullable String countString) {
        if (countString != null || stack.getCount() < 1000) {
            super.renderSlotContents(graphics, stack, slot, countString);
            return;
        }
        // Draw the item without its count, then the 4-digit count at 3/4 size so it stays inside the slot
        super.renderSlotContents(graphics, stack, slot, "");
        String count = String.valueOf(stack.getCount());
        float scale = 0.75f;
        graphics.pose().pushPose();
        graphics.pose().translate(slot.x + 17 - font.width(count) * scale, slot.y + 17 - font.lineHeight * scale + 1, 200);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, count, 0, 0, 0xFFFFFF, true);
        graphics.pose().popPose();
    }
}
