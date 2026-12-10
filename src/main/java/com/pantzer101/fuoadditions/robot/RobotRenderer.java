package com.pantzer101.fuoadditions.robot;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Draws the mod's robots with the slim player model, so each texture is a normal 64x64 skin (outer layer and
 * separate left limbs included). Anything painted in the matching _glow texture lights up in the dark.
 * Cinder Sentries also raise their arms and burn brighter while charging a shot.
 */
public class RobotRenderer<T extends Mob> extends HumanoidMobRenderer<T, PlayerModel<T>> {
    private static final int FULL_BRIGHT = 0xF000F0;
    private final ResourceLocation texture;
    private final RenderType glow;

    public RobotRenderer(EntityRendererProvider.Context context, String name) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.5f);
        this.texture = ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "textures/entity/" + name + ".png");
        this.glow = RenderType.eyes(ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "textures/entity/" + name + "_glow.png"));
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                    float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
                float b = glowBrightness(entity, partialTick);
                getParentModel().renderToBuffer(pose, buffers.getBuffer(glow), FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                        FastColor.ARGB32.colorFromFloat(1, b, b, b));
            }
        });
    }

    /** How strongly the glow texture shines, 0-1. Cinder Sentries smoulder, then flare up as a shot charges. */
    private static float glowBrightness(Mob entity, float partialTick) {
        if (!(entity instanceof CinderSentry sentry)) return 1;
        float charge = sentry.chargeProgress(partialTick);
        if (charge <= 0) return 0.65f;
        float flicker = Mth.sin((entity.tickCount + partialTick) * (1.2f + charge)) * 0.08f * charge;
        return Mth.clamp(0.65f + 0.35f * charge + flicker, 0, 1);
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        // Both arms up and aimed while charging (the bow pose raises both)
        boolean charging = entity instanceof CinderSentry sentry && sentry.isCharging();
        getModel().rightArmPose = charging ? HumanoidModel.ArmPose.BOW_AND_ARROW : HumanoidModel.ArmPose.EMPTY;
        getModel().leftArmPose = HumanoidModel.ArmPose.EMPTY;
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FedUpOnionsAdditions.BUNKER_GUARD.get(), context -> new RobotRenderer<>(context, "bunker_guard"));
        event.registerEntityRenderer(FedUpOnionsAdditions.CINDER_SENTRY.get(), context -> new RobotRenderer<>(context, "cinder_sentry"));
    }
}
