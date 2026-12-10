package com.pantzer101.fuoadditions.satchel;

import java.util.List;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import com.pantzer101.fuoadditions.ClientConfig;

import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;

/** Client-only: the station wheel, and the key that opens it from the satchel's Curios slot. */
public final class SatchelClient {
    public static final KeyMapping OPEN_SATCHEL = new KeyMapping(
            "key.fuoadditions.open_satchel",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "key.categories.fuoadditions");

    private SatchelClient() {}

    public static void init() {
        WorkstationSatchelItem.openPicker = stack -> openWheel(WorkstationSatchel.stations(stack), false);
    }

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_SATCHEL);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        while (OPEN_SATCHEL.consumeClick()) {
            Player player = Minecraft.getInstance().player;
            if (player == null) return;
            if (WorkstationSatchel.wornInCurios(player)) openWheel(WorkstationSatchel.worn(player), true); // without one worn, the key does nothing
        }
    }

    /** Opens the wheel of one satchel's stations (the one used, or the worn one for the key); with just one there's nothing to pick. */
    private static void openWheel(java.util.Set<Station> packed, boolean fromKey) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        List<Station> stations = Station.alphabetical(packed);
        if (stations.isEmpty()) {
            minecraft.player.displayClientMessage(Component.translatable("message.fuoadditions.workstation_satchel.empty").withStyle(ChatFormatting.RED), true);
        } else if (stations.size() == 1) {
            playOpenSound(minecraft);
            choose(stations.get(0));
        } else {
            playOpenSound(minecraft);
            // Hold mode (the default) picks on release; otherwise the key just opens it and you click
            minecraft.setScreen(new WheelScreen(stations, fromKey && ClientConfig.SATCHEL_HOLD_KEY.get()));
        }
    }

    /** A leathery rustle as the satchel opens. Only the player opening it hears it. */
    private static void playOpenSound(Minecraft minecraft) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BUNDLE_DROP_CONTENTS, 1.0f, 0.8f));
    }

    /** The station opened last (this session): a quick tap of the key reopens it. */
    private static Station lastStation;
    /** Let go of the key within this many ticks without pointing at anything = a tap. */
    private static final int TAP_TICKS = 5;

    private static void choose(Station station) {
        lastStation = station;
        PacketDistributor.sendToServer(new OpenStationPayload(station.id()));
    }

    /**
     * Station icons in a ring; the one toward the mouse is selected. Click to open it. Opened with the key, it also
     * opens the selected station when the key is let go, so a quick hold-flick-release works.
     */
    private static final class WheelScreen extends Screen {
        private static final int RADIUS = 72;
        private static final int DEAD_ZONE = 18;
        /** Widest a label line gets: clear of the icon boxes on the ring. */
        private static final int LABEL_WIDTH = 2 * (RADIUS - 13) - 12;

        private final List<Station> stations;
        private boolean fromKey; // true while the key that opened it is still held
        private int age;
        private int hovered = -1;

        WheelScreen(List<Station> stations, boolean fromKey) {
            super(Component.translatable("item.fuoadditions.workstation_satchel"));
            this.stations = stations;
            this.fromKey = fromKey;
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        @Override
        public void tick() {
            age++;
            if (!fromKey) return;
            long window = Minecraft.getInstance().getWindow().getWindow();
            InputConstants.Key key = OPEN_SATCHEL.getKey();
            boolean held = key.getType() == InputConstants.Type.MOUSE
                    ? GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS
                    : InputConstants.isKeyDown(window, key.getValue());
            if (!held) {
                if (hovered >= 0) pick(hovered);
                else if (age <= TAP_TICKS && stations.contains(lastStation)) pick(stations.indexOf(lastStation)); // a tap: reopen the last one
                else onClose(); // let go pointing at nothing: cancel
            }
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            super.render(graphics, mouseX, mouseY, partialTick);
            int cx = width / 2;
            int cy = height / 2;
            hovered = hoveredAt(mouseX - cx, mouseY - cy);

            for (int i = 0; i < stations.size(); i++) {
                double angle = angleOf(i);
                int x = cx + (int) Math.round(Math.cos(angle) * RADIUS);
                int y = cy + (int) Math.round(Math.sin(angle) * RADIUS);
                boolean selected = i == hovered;
                int half = selected ? 13 : 11;
                graphics.fill(x - half, y - half, x + half, y + half, selected ? 0xC04ECDC4 : 0x90000000);
                // The last-used station has a gold frame: tap the key to reopen it
                int outline = selected ? 0xFFFFFFFF : stations.get(i) == lastStation ? 0xFFE0B040 : 0x60FFFFFF;
                graphics.renderOutline(x - half, y - half, half * 2, half * 2, outline);
                graphics.renderItem(stations.get(i).icon(), x - 8, y - 8);
            }

            if (hovered >= 0) {
                // Wrapped to fit inside the ring, centred as a block
                List<FormattedCharSequence> lines = font.split(stations.get(hovered).blockName(), LABEL_WIDTH);
                int top = cy - lines.size() * font.lineHeight / 2;
                for (int line = 0; line < lines.size(); line++) {
                    graphics.drawCenteredString(font, lines.get(line), cx, top + line * font.lineHeight, 0xFFFFFF);
                }
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            int index = hoveredAt((int) mouseX - width / 2, (int) mouseY - height / 2);
            if (index >= 0) {
                pick(index);
                return true;
            }
            onClose();
            return true;
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            if (keyCode >= GLFW.GLFW_KEY_1 && keyCode < GLFW.GLFW_KEY_1 + stations.size()) {
                pick(keyCode - GLFW.GLFW_KEY_1);
                return true;
            }
            if (!fromKey && OPEN_SATCHEL.matches(keyCode, scanCode)) { // pressed again: close (not key-repeat while held)
                onClose();
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        private void pick(int index) {
            onClose();
            choose(stations.get(index));
        }

        /** Station i's direction, clockwise from straight up. */
        private double angleOf(int i) {
            return -Math.PI / 2 + i * 2 * Math.PI / stations.size();
        }

        private int hoveredAt(int dx, int dy) {
            if (dx * dx + dy * dy < DEAD_ZONE * DEAD_ZONE) return -1;
            double step = 2 * Math.PI / stations.size();
            double angle = Math.atan2(dy, dx) + Math.PI / 2; // 0 = up, clockwise
            int index = (int) Math.round(angle / step);
            return Math.floorMod(index, stations.size());
        }
    }
}
