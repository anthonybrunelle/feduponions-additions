package com.pantzer101.fuoadditions.tidestar;

import java.util.List;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/**
 * Tidestar armor that shimmers while worn. Minecraft doesn't animate armor textures, so this picks one of
 * {@link #FRAMES} pre-drawn frames (textures/models/armor/tidestar_layer_{1,2}_{frame}.png) from the game clock,
 * at the same speed as the animated item icons (3 ticks a frame).
 *
 * <p>Each piece also has its own bonus: the helmet lets you look at endermen, the chestplate keeps piglins
 * neutral, the leggings keep phantoms away and the boots make you swim faster.
 */
public class TidestarArmorItem extends ArmorItem {
    public static final int FRAMES = 16;
    private static final int TICKS_PER_FRAME = 3;
    private static final ResourceLocation[][] TEXTURES = new ResourceLocation[2][FRAMES];
    /** Boots: +50% swim speed. */
    public static final double SWIM_BONUS = 0.5;
    private static final ResourceLocation SWIM_ID = ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "tidestar_boots_swim");

    static {
        for (int layer = 0; layer < 2; layer++) {
            for (int frame = 0; frame < FRAMES; frame++) {
                TEXTURES[layer][frame] = ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID,
                        "textures/models/armor/tidestar_layer_" + (layer + 1) + "_" + frame + ".png");
            }
        }
    }

    private ItemAttributeModifiers modifiers;

    public TidestarArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        if (modifiers == null) {
            var base = super.getDefaultAttributeModifiers();
            modifiers = getType() != Type.BOOTS ? base : base.withModifierAdded(NeoForgeMod.SWIM_SPEED,
                    new AttributeModifier(SWIM_ID, SWIM_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.FEET);
        }
        return modifiers;
    }

    @Override
    public boolean isEnderMask(ItemStack stack, Player player, EnderMan enderMan) {
        return getType() == Type.HELMET;
    }

    @Override
    public boolean makesPiglinsNeutral(ItemStack stack, LivingEntity wearer) {
        return getType() == Type.CHESTPLATE;
    }

    /** Leggings: phantoms won't pick the wearer as a target. */
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Phantom && event.getNewAboutToBeSetTarget() instanceof LivingEntity target
                && target.getItemBySlot(EquipmentSlot.LEGS).is(TidestarGear.LEGGINGS.get())) {
            event.setCanceled(true);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.fuoadditions.tidestar_armor.bonus." + getType().getName())
                .withStyle(ChatFormatting.AQUA));
    }

    @Override
    public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean innerModel) {
        if (entity == null) return null; // no clock to go by: use the plain texture
        if (!com.pantzer101.fuoadditions.ClientConfig.ANIMATE_TIDESTAR_ARMOR.get()) return null; // turned off in the client config
        return TEXTURES[innerModel ? 1 : 0][frame(entity.level().getGameTime())];
    }

    static int frame(long gameTime) {
        return (int) ((gameTime / TICKS_PER_FRAME) % FRAMES);
    }
}
