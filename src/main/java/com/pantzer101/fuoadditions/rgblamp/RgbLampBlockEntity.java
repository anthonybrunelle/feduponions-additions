package com.pantzer101.fuoadditions.rgblamp;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stores the lamp's color, any in-progress fade, and the computer brightness override.
 * Fades run on both sides: the server sends the fade once and the client animates it locally.
 */
public class RgbLampBlockEntity extends BlockEntity {
    public static final int DEFAULT_COLOR = 0xFFFFFF;

    private int color = DEFAULT_COLOR;
    private int computerBrightness = -1; // -1 means redstone controls brightness

    private int fadeFrom;
    private int fadeTo;
    private int fadeElapsed;
    private int fadeDuration; // 0 means no fade in progress

    private RgbLampPeripheral peripheral;

    public RgbLampBlockEntity(BlockPos pos, BlockState state) {
        super(FedUpOnionsAdditions.RGB_LAMP_BLOCK_ENTITY.get(), pos, state);
    }

    public int getColor() {
        return color;
    }

    /** Sets the color instantly, cancelling any fade. */
    public void setColor(int rgb) {
        color = rgb & 0xFFFFFF;
        fadeDuration = 0;
        sync();
    }

    /** Fades smoothly to a color over the given number of ticks. */
    public void fadeTo(int rgb, int ticks) {
        if (ticks <= 0) {
            setColor(rgb);
            return;
        }
        fadeFrom = color;
        fadeTo = rgb & 0xFFFFFF;
        fadeElapsed = 0;
        fadeDuration = ticks;
        sync();
    }

    public boolean isFading() {
        return fadeDuration > 0;
    }

    public int getComputerBrightness() {
        return computerBrightness;
    }

    /** Sets a computer brightness override (0 to 15), or -1 to hand control back to redstone. */
    public void setComputerBrightness(int brightness) {
        computerBrightness = brightness;
        setChanged();
        if (level != null) {
            RgbLampBlock.updateBrightness(level, worldPosition);
        }
    }

    public int getBrightness() {
        return getBlockState().getValue(RgbLampBlock.BRIGHTNESS);
    }

    public RgbLampPeripheral peripheral() {
        if (peripheral == null) {
            peripheral = new RgbLampPeripheral(this);
        }
        return peripheral;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, RgbLampBlockEntity lamp) {
        if (lamp.fadeDuration <= 0) return;

        lamp.fadeElapsed++;
        if (lamp.fadeElapsed >= lamp.fadeDuration) {
            lamp.color = lamp.fadeTo;
            lamp.fadeDuration = 0;
        } else {
            lamp.color = lerp(lamp.fadeFrom, lamp.fadeTo, (float) lamp.fadeElapsed / lamp.fadeDuration);
        }

        if (level.isClientSide) {
            lamp.markRenderDirty();
        } else {
            lamp.setChanged();
        }
    }

    private static int lerp(int from, int to, float t) {
        int r = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t);
        int g = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t);
        int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
        return (r << 16) | (g << 8) | b;
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Client only: re-tint the block after its color changes. */
    private void markRenderDirty() {
        if (level != null && level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("color", color);
        tag.putInt("computer_brightness", computerBrightness);
        if (fadeDuration > 0) {
            tag.putInt("fade_from", fadeFrom);
            tag.putInt("fade_to", fadeTo);
            tag.putInt("fade_elapsed", fadeElapsed);
            tag.putInt("fade_duration", fadeDuration);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        color = tag.contains("color") ? tag.getInt("color") : DEFAULT_COLOR;
        computerBrightness = tag.contains("computer_brightness") ? tag.getInt("computer_brightness") : -1;
        fadeDuration = tag.getInt("fade_duration");
        if (fadeDuration > 0) {
            fadeFrom = tag.getInt("fade_from");
            fadeTo = tag.getInt("fade_to");
            fadeElapsed = tag.getInt("fade_elapsed");
        }
        markRenderDirty();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
