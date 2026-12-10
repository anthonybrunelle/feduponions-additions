package com.pantzer101.fuoadditions.trough;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;

/** Draws the food lying in the trough: one item per filled slot, in a 3×3 grid. */
public class FeedingTroughRenderer implements BlockEntityRenderer<FeedingTroughBlockEntity> {
    public FeedingTroughRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FeedingTroughBlockEntity trough, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        var items = Minecraft.getInstance().getItemRenderer();
        for (int slot = 0; slot < FeedingTroughBlockEntity.SLOTS; slot++) {
            var stack = trough.food().getItem(slot);
            if (stack.isEmpty()) continue;
            // Up to 4 copies per slot, more as the stack fills, piled a little higher each time
            int copies = Math.min(4, Math.max(1, (stack.getCount() * 4 + stack.getMaxStackSize() - 1) / stack.getMaxStackSize()));
            for (int copy = 0; copy < copies; copy++) {
                int seed = slot * 4 + copy;
                pose.pushPose();
                pose.translate(0.3 + (slot % 3) * 0.2 + jitter(seed, 1), 2.2 / 16 + copy * 0.03 + slot * 0.002,
                        0.3 + (slot / 3) * 0.2 + jitter(seed, 2));
                pose.mulPose(Axis.YP.rotationDegrees(seed * 47 + copy * 83));
                pose.mulPose(Axis.XP.rotationDegrees(90));
                pose.scale(0.35f, 0.35f, 0.35f);
                items.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, trough.getLevel(), seed);
                pose.popPose();
            }
        }
    }

    /** A small fixed offset (about ±0.06 blocks) so piled copies don't sit exactly on top of each other. */
    private static double jitter(int seed, int axis) {
        int h = (seed * 73856093) ^ (axis * 19349663);
        return ((h >>> 8) % 100) / 100.0 * 0.12 - 0.06;
    }
}
