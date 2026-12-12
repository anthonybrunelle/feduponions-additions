package com.pantzer101.fuoadditions.crate;

import javax.annotation.Nullable;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The Storage Crate screen: the double chest background, with 3- and 4-digit counts drawn smaller to fit. Middle-click sorts. */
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

    /** "Sort Mass Storage Crate" in Controls: middle mouse by default, only active in screens. */
    public static final KeyMapping SORT_KEY = new KeyMapping("key.fuoadditions.sort_crate", KeyConflictContext.GUI,
            InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_MIDDLE, "key.categories.fuoadditions");

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(SORT_KEY);
    }

    /*
     * The sort key, caught as screen events at the highest priority so mods that also use middle-click in
     * inventories (Mouse Tweaks, sorting mods) don't swallow it first.
     * A mouse button sorts when over the crate's slots; a keyboard key sorts anywhere in the crate screen.
     */
    public static void onMouseClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof StorageCrateScreen screen)
                || !SORT_KEY.isActiveAndMatches(InputConstants.Type.MOUSE.getOrCreate(event.getButton()))) return;
        Slot slot = screen.getSlotUnderMouse();
        if (slot == null || slot.index >= CrateItemHandler.SLOTS) return;
        if (screen.sort()) event.setCanceled(true);
    }

    public static void onKeyPress(ScreenEvent.KeyPressed.Pre event) {
        if (event.getScreen() instanceof StorageCrateScreen screen
                && SORT_KEY.isActiveAndMatches(InputConstants.getKey(event.getKeyCode(), event.getScanCode()))
                && screen.sort()) {
            event.setCanceled(true);
        }
    }

    /** Asks the server to sort (vanilla's menu-button packet). */
    private boolean sort() {
        if (minecraft == null || minecraft.gameMode == null) return false;
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, StorageCrateMenu.SORT_BUTTON);
        return true;
    }

    @Override
    protected void renderSlotContents(GuiGraphics graphics, ItemStack stack, Slot slot, @Nullable String countString) {
        if (countString != null || stack.getCount() < 100) {
            super.renderSlotContents(graphics, stack, slot, countString);
            return;
        }
        // Draw the item without its count, then the count smaller so 3 and 4 digits stay inside the slot
        super.renderSlotContents(graphics, stack, slot, "");
        String count = String.valueOf(stack.getCount());
        float scale = count.length() >= 4 ? 0.6f : 0.75f;
        graphics.pose().pushPose();
        graphics.pose().translate(slot.x + 17 - font.width(count) * scale, slot.y + 17 - font.lineHeight * scale + 1, 200);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, count, 0, 0, 0xFFFFFF, true);
        graphics.pose().popPose();
    }
}
