package com.pantzer101.fuoadditions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Client-only: a chime once the game has loaded and the main menu is showing, so you can tab back in. */
public final class LoadChime {
    private LoadChime() {}

    private static boolean played;

    public static void onScreenRender(ScreenEvent.Render.Post event) {
        if (played || !(event.getScreen() instanceof TitleScreen)) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getOverlay() != null) return; // still behind the loading screen
        played = true; // only the first time, not every return to the menu
        if (ClientConfig.LOAD_CHIME.get()) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.0f));
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.0f, 0.8f));
        }
    }
}
