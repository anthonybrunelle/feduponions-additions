package com.pantzer101.fuoadditions.homekey;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;

/** Client-only: the keybind that uses a Home Key worn in a Curios slot. */
public final class HomeKeyClient {
    public static final KeyMapping USE_HOME_KEY = new KeyMapping(
            "key.fuoadditions.use_home_key",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "key.categories.fuoadditions");

    private HomeKeyClient() {}

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(USE_HOME_KEY);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        while (USE_HOME_KEY.consumeClick()) {
            PacketDistributor.sendToServer(UseHomeKeyPayload.INSTANCE);
        }
    }
}
