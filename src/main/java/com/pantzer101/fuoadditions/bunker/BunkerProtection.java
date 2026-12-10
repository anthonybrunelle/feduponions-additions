package com.pantzer101.fuoadditions.bunker;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/**
 * A bunker's computer is set into its wall, so it's as unbreakable as the wall until the bunker opens.
 * A computer counts as the bunker's when it touches a Bunker Lock. Creative players can still break it.
 */
public final class BunkerProtection {
    private BunkerProtection() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BunkerProtection::onBreak);
        NeoForge.EVENT_BUS.addListener(BunkerProtection::onExplosion);
        NeoForge.EVENT_BUS.addListener(BunkerProtection::onMobBreak);
    }

    /** CC computers of any kind (normal, advanced, command). */
    static boolean isComputer(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getNamespace().equals("computercraft") && id.getPath().startsWith("computer");
    }

    public static boolean isProtected(BlockGetter level, BlockPos pos) {
        if (!isComputer(level.getBlockState(pos))) return false;
        for (Direction dir : Direction.values()) {
            if (level.getBlockState(pos.relative(dir)).is(FedUpOnionsAdditions.BUNKER_LOCK.get())) return true;
        }
        return false;
    }

    static void onBreak(BlockEvent.BreakEvent event) {
        if (!event.getPlayer().isCreative() && isProtected(event.getLevel(), event.getPos())) event.setCanceled(true);
    }

    static void onExplosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(pos -> isProtected(event.getLevel(), pos));
    }

    static void onMobBreak(LivingDestroyBlockEvent event) {
        if (isProtected(event.getEntity().level(), event.getPos())) event.setCanceled(true);
    }
}
