package com.pantzer101.fuoadditions.rgblamp;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * Lua API for the RGB Lamp. Peripheral type: "rgb_lamp".
 *
 * <pre>
 * local lamp = peripheral.find("rgb_lamp")
 * lamp.setColor(0xFF8800)           -- hex color
 * lamp.setColorRGB(255, 136, 0)     -- red, green, blue from 0 to 255
 * lamp.getColor()                   -- current color as a number
 * lamp.getColorRGB()                -- current color as red, green, blue
 * lamp.fadeTo(0x0000FF, 2)          -- fade to a color over 2 seconds
 * lamp.isFading()
 * lamp.setBrightness(15)            -- 0 to 15, overrides redstone
 * lamp.getBrightness()
 * lamp.useRedstone()                -- hand brightness back to redstone
 * </pre>
 */
public class RgbLampPeripheral implements IPeripheral {
    private static final double MAX_FADE_SECONDS = 600;

    private final RgbLampBlockEntity lamp;

    public RgbLampPeripheral(RgbLampBlockEntity lamp) {
        this.lamp = lamp;
    }

    /** Exposes every RGB Lamp to CC: Tweaked computers, from any side. */
    public static void registerCapability(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(PeripheralCapability.get(), FedUpOnionsAdditions.RGB_LAMP_BLOCK_ENTITY.get(),
                (lamp, side) -> lamp.peripheral());
    }

    @Override
    public String getType() {
        return "rgb_lamp";
    }

    @Override
    public boolean equals(IPeripheral other) {
        return other instanceof RgbLampPeripheral o && o.lamp == lamp;
    }

    @Override
    public Object getTarget() {
        return lamp;
    }

    @LuaFunction(mainThread = true)
    public final void setColor(int hex) throws LuaException {
        lamp.setColor(checkHex(hex));
    }

    @LuaFunction(mainThread = true)
    public final void setColorRGB(int r, int g, int b) throws LuaException {
        lamp.setColor((checkChannel(r) << 16) | (checkChannel(g) << 8) | checkChannel(b));
    }

    @LuaFunction
    public final int getColor() {
        return lamp.getColor();
    }

    @LuaFunction
    public final MethodResult getColorRGB() {
        int c = lamp.getColor();
        return MethodResult.of((c >> 16) & 0xFF, (c >> 8) & 0xFF, c & 0xFF);
    }

    @LuaFunction(mainThread = true)
    public final void fadeTo(int hex, double seconds) throws LuaException {
        if (!Double.isFinite(seconds) || seconds < 0 || seconds > MAX_FADE_SECONDS) {
            throw new LuaException("Fade time must be between 0 and " + (int) MAX_FADE_SECONDS + " seconds");
        }
        lamp.fadeTo(checkHex(hex), (int) Math.round(seconds * 20));
    }

    @LuaFunction
    public final boolean isFading() {
        return lamp.isFading();
    }

    @LuaFunction(mainThread = true)
    public final void setBrightness(int brightness) throws LuaException {
        if (brightness < 0 || brightness > 15) {
            throw new LuaException("Brightness must be between 0 and 15");
        }
        lamp.setComputerBrightness(brightness);
    }

    @LuaFunction
    public final int getBrightness() {
        return lamp.getBrightness();
    }

    @LuaFunction(mainThread = true)
    public final void useRedstone() {
        lamp.setComputerBrightness(-1);
    }

    private static int checkHex(int hex) throws LuaException {
        if (hex < 0 || hex > 0xFFFFFF) {
            throw new LuaException("Color must be between 0x000000 and 0xFFFFFF");
        }
        return hex;
    }

    private static int checkChannel(int value) throws LuaException {
        if (value < 0 || value > 255) {
            throw new LuaException("Red, green and blue must each be between 0 and 255");
        }
        return value;
    }
}
