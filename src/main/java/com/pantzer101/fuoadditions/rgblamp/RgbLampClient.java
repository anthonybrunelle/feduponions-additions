package com.pantzer101.fuoadditions.rgblamp;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Client only: tints the lamp's glass panel (tint index 0) with its color, dimmed when the lamp is low or off. */
public final class RgbLampClient {
    private static final float MIN_GLOW = 0.35f;

    private RgbLampClient() {}

    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> {
            if (tintIndex != 0) return 0xFFFFFFFF;
            int color = RgbLampBlockEntity.DEFAULT_COLOR;
            if (level != null && pos != null && level.getBlockEntity(pos) instanceof RgbLampBlockEntity lamp) {
                color = lamp.getColor();
            }
            float glow = MIN_GLOW + (1 - MIN_GLOW) * state.getValue(RgbLampBlock.BRIGHTNESS) / 15f;
            int r = Math.round(((color >> 16) & 0xFF) * glow);
            int g = Math.round(((color >> 8) & 0xFF) * glow);
            int b = Math.round((color & 0xFF) * glow);
            return 0xFF000000 | (r << 16) | (g << 8) | b;
        }, FedUpOnionsAdditions.RGB_LAMP.get());
    }

    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> 0xFFFFFFFF, FedUpOnionsAdditions.RGB_LAMP_ITEM.get());
    }
}
