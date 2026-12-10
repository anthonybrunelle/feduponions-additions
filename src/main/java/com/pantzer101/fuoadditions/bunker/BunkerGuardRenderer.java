package com.pantzer101.fuoadditions.bunker;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Draws the Bunker Guard with the slim player model, so its texture is a normal 64x64 skin (outer layer and
 * separate left limbs included). Anything painted in the glow texture lights up in the dark.
 */
public class BunkerGuardRenderer extends HumanoidMobRenderer<BunkerGuard, PlayerModel<BunkerGuard>> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "textures/entity/bunker_guard.png");
    private static final RenderType GLOW =
            RenderType.eyes(ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "textures/entity/bunker_guard_glow.png"));

    public BunkerGuardRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.5f);
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(BunkerGuard guard) {
        return TEXTURE;
    }

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FedUpOnionsAdditions.BUNKER_GUARD.get(), BunkerGuardRenderer::new);
    }
}
