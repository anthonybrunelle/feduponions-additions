package com.pantzer101.fuoadditions.homekey;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;
import com.pantzer101.fuoadditions.FedUpOnionsAdditions;
import com.pantzer101.fuoadditions.ServerConfig;
import com.pantzer101.fuoadditions.starfall.StarfallClient;

import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;

/** Client-only: the keybind that uses a Home Key worn in a Curios slot, and the recharge countdown. */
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

    // ------------------------------------------------------------------ recharge countdown

    /** How much of the recharge is left, from 0 (ready) to 1 (just used). */
    private static float rechargeLeft(Player player) {
        return player.getCooldowns().getCooldownPercent(FedUpOnionsAdditions.HOME_KEY.get(), 0f);
    }

    /** Seconds until this player's Home Key is ready again, or 0. */
    public static int secondsLeft() {
        Player player = Minecraft.getInstance().player;
        if (player == null || !ServerConfig.loaded()) return 0;
        return (int) Math.ceil(rechargeLeft(player) * ServerConfig.HOME_KEY_COOLDOWN_SECONDS.getAsInt());
    }

    /** The recharge bar, drawn above the hotbar while a Home Key is in a hand, like the Starfall Bow's. */
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.OVERLAY_MESSAGE,
                ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "home_key_recharge"), HomeKeyClient::renderRecharge);
    }

    private static void renderRecharge(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui) return;
        if (!player.getMainHandItem().is(FedUpOnionsAdditions.HOME_KEY.get()) && !player.getOffhandItem().is(FedUpOnionsAdditions.HOME_KEY.get())) return;
        int seconds = secondsLeft();
        if (seconds <= 0) return;

        int segments = 10;
        int filled = Math.round(segments * (1.0f - rechargeLeft(player)));
        Component text = Component.translatable("message.fuoadditions.home_key.recharging").withStyle(ChatFormatting.DARK_AQUA)
                .append(Component.literal(" " + "■".repeat(filled)).withStyle(ChatFormatting.AQUA))
                .append(Component.literal("■".repeat(segments - filled)).withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.literal(" " + seconds + "s").withStyle(ChatFormatting.GRAY));
        Font font = minecraft.font;
        int width = font.width(text);
        int y = graphics.guiHeight() - Math.max(Math.max(minecraft.gui.leftHeight, minecraft.gui.rightHeight) + 9, 68);
        if (StarfallClient.showingRecharge(player)) y -= 12; // bow in the other hand: sit above its bar
        graphics.drawStringWithBackdrop(font, text, (graphics.guiWidth() - width) / 2, y - 4, width, 0xFFFFFFFF);
    }
}
