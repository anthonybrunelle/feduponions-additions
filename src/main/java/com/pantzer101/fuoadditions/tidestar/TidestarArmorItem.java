package com.pantzer101.fuoadditions.tidestar;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;

/**
 * Tidestar armor that shimmers while worn. Minecraft doesn't animate armor textures, so this picks one of
 * {@link #FRAMES} pre-drawn frames (textures/models/armor/tidestar_layer_{1,2}_{frame}.png) from the game clock,
 * at the same speed as the animated item icons (3 ticks a frame).
 */
public class TidestarArmorItem extends ArmorItem {
    public static final int FRAMES = 16;
    private static final int TICKS_PER_FRAME = 3;
    private static final ResourceLocation[][] TEXTURES = new ResourceLocation[2][FRAMES];

    static {
        for (int layer = 0; layer < 2; layer++) {
            for (int frame = 0; frame < FRAMES; frame++) {
                TEXTURES[layer][frame] = ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID,
                        "textures/models/armor/tidestar_layer_" + (layer + 1) + "_" + frame + ".png");
            }
        }
    }

    public TidestarArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean innerModel) {
        if (entity == null) return null; // no clock to go by: use the plain texture
        return TEXTURES[innerModel ? 1 : 0][frame(entity.level().getGameTime())];
    }

    static int frame(long gameTime) {
        return (int) ((gameTime / TICKS_PER_FRAME) % FRAMES);
    }
}
