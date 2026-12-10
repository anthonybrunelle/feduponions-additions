package com.pantzer101.fuoadditions;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Grants the advancements that vanilla triggers can't detect (they use a "minecraft:impossible" criterion
 * named "code"): data/fuoadditions/advancement/...
 */
public final class ModAdvancements {
    private ModAdvancements() {}

    public static final String BUNKER_CONNECT = "bunker/connect";
    public static final String BUNKER_OPEN = "bunker/open";
    public static final String STAR_SHOWER = "starfall/shower";
    public static final String COMET_KILL = "starfall/comet";
    public static final String FIND_GEODUDE = "geodude";

    public static void award(Entity entity, String path) {
        if (!(entity instanceof ServerPlayer player)) return;
        var holder = player.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, path));
        if (holder == null) return;
        var progress = player.getAdvancements().getOrStartProgress(holder);
        for (String criterion : progress.getRemainingCriteria()) player.getAdvancements().award(holder, criterion);
    }

    /** Awards every player within {@code radius} blocks of {@code pos}. */
    public static void awardNearby(ServerLevel level, BlockPos pos, double radius, String path) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos.getCenter()) <= radius * radius) award(player, path);
        }
    }
}
