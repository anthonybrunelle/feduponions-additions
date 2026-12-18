package com.pantzer101.fuoadditions.starfall;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.pantzer101.fuoadditions.tidestar.TidestarGear;
import com.pantzer101.fuoadditions.tidestar.TidestarSwordItem;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Client-only setup for the Starfall Bow: renderers, the sparkle particle, the draw animation and the zoom. */
public final class StarfallClient {
    private StarfallClient() {}

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FedUpOnionsAdditions.STAR_ARROW.get(), StarArrowRenderer::new);
        event.registerEntityRenderer(FedUpOnionsAdditions.FALLING_STAR.get(), NoopRenderer::new); // drawn entirely with particles
        event.registerEntityRenderer(FedUpOnionsAdditions.STAR_SHOWER.get(), NoopRenderer::new);
    }

    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(FedUpOnionsAdditions.STAR_SPARKLE.get(), StarSparkleParticle.Provider::new);
    }

    /**
     * The same "pull" and "pulling" properties as the vanilla bow, so the item model can show the draw.
     * Unlike vanilla, "being drawn" is checked by hand rather than by stack identity: while recharging, the bow's
     * cooldown component changes every few ticks, the server sends a fresh copy of the stack, and for a frame the
     * held stack and the use item would be different objects, flashing the bow back to its idle texture.
     */
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            var bow = FedUpOnionsAdditions.STARFALL_BOW.get();
            ItemProperties.register(bow, ResourceLocation.withDefaultNamespace("pull"), (stack, level, entity, seed) ->
                    isBeingDrawn(stack, entity) ? (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / 20.0f : 0.0f);
            ItemProperties.register(bow, ResourceLocation.withDefaultNamespace("pulling"), (stack, level, entity, seed) ->
                    isBeingDrawn(stack, entity) ? 1.0f : 0.0f);
        });
    }

    private static boolean isBeingDrawn(ItemStack stack, @Nullable LivingEntity entity) {
        return entity != null && entity.isUsingItem()
                && (entity.getUseItem() == stack || entity.getItemInHand(entity.getUsedItemHand()) == stack);
    }

    /**
     * The Star Shower recharge, drawn where action bar messages go, but only while the bow is in a hand:
     * it vanishes the moment you switch away instead of fading out.
     */
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.OVERLAY_MESSAGE,
                ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "starfall_recharge"), StarfallClient::renderRecharge);
    }

    private static void renderRecharge(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui) return;
        Component text = rechargeText(player.getMainHandItem());
        if (text == null) text = rechargeText(player.getOffhandItem());
        if (text == null) return;
        Font font = minecraft.font;
        int width = font.width(text);
        int y = graphics.guiHeight() - Math.max(Math.max(minecraft.gui.leftHeight, minecraft.gui.rightHeight) + 9, 68);
        graphics.drawStringWithBackdrop(font, text, (graphics.guiWidth() - width) / 2, y - 4, width, 0xFFFFFFFF);
    }

    /** Whether a recharge bar (Star Shower or Tidal Wave) is on screen (so other bars can make room). */
    public static boolean showingRecharge(Player player) {
        return rechargeText(player.getMainHandItem()) != null || rechargeText(player.getOffhandItem()) != null;
    }

    /** The recharge bar for a Starfall Bow or Tidestar Sword that's recharging, else null. */
    @Nullable
    private static Component rechargeText(ItemStack stack) {
        if (stack.is(FedUpOnionsAdditions.STARFALL_BOW.get()) && StarfallBowItem.cooldown(stack) > 0) {
            return StarfallBowItem.rechargeMessage(StarfallBowItem.cooldown(stack));
        }
        if (stack.is(TidestarGear.SWORD.get()) && TidestarSwordItem.cooldown(stack) > 0) {
            return TidestarSwordItem.rechargeMessage(TidestarSwordItem.cooldown(stack));
        }
        return null;
    }

    /** The "Ready!" message for a charged bow or sword, else null. */
    @Nullable
    private static Component readyText(ItemStack stack) {
        if (stack.is(FedUpOnionsAdditions.STARFALL_BOW.get()) && StarfallBowItem.cooldown(stack) <= 0) return StarfallBowItem.readyMessage();
        if (stack.is(TidestarGear.SWORD.get()) && TidestarSwordItem.cooldown(stack) <= 0) return TidestarSwordItem.readyMessage();
        return null;
    }

    private static Item wasHolding;

    /** Switching to a charged bow or sword says so, like when the recharge ends. */
    public static void onClientTick(ClientTickEvent.Post event) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            wasHolding = null;
            return;
        }
        ItemStack main = player.getMainHandItem();
        Item holding = main.getItem();
        if (holding != wasHolding) {
            Component ready = readyText(main);
            if (ready != null) Minecraft.getInstance().gui.setOverlayMessage(ready, false);
        }
        wasHolding = holding;
    }

    /** Zoom in while drawing, like a vanilla bow (vanilla only does it for its own bow). */
    public static void onComputeFov(ComputeFovModifierEvent event) {
        Player player = event.getPlayer();
        if (!player.isUsingItem() || !player.getUseItem().is(FedUpOnionsAdditions.STARFALL_BOW.get())) return;
        float draw = Mth.clamp(player.getTicksUsingItem() / 20.0f, 0.0f, 1.0f);
        event.setNewFovModifier(event.getNewFovModifier() * (1.0f - draw * draw * 0.15f));
    }

    /** The arrow glows: always drawn at full brightness. */
    static class StarArrowRenderer extends ArrowRenderer<StarArrow> {
        private static final ResourceLocation TEXTURE =
                ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "textures/entity/star_arrow.png");

        StarArrowRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(StarArrow arrow) {
            return TEXTURE;
        }

        @Override
        protected int getBlockLightLevel(StarArrow arrow, BlockPos pos) {
            return 15;
        }
    }
}
