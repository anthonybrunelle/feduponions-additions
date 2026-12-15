package com.pantzer101.fuoadditions.wither;

import java.util.Collection;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * Easier wither skeleton farming:
 * - a wither skeleton that doesn't drop its skull has a 50% chance to drop a Wither Skull Fragment (9 craft a skull)
 * - skeletons that spawn in the Nether become wither skeletons, keeping their gear (so some have bows)
 */
public final class WitherTweaks {
    private WitherTweaks() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(WitherTweaks::onDrops);
        NeoForge.EVENT_BUS.addListener(WitherTweaks::onJoin);
    }

    // ------------------------------------------------------------------ drops

    private static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof WitherSkeleton wither) adjustDrops(wither, event.getDrops());
    }

    /** Chance of a fragment when the skull doesn't drop. */
    public static final float FRAGMENT_CHANCE = 0.5f;

    /** Maybe adds a fragment to a wither skeleton's drops if they have no skull. */
    public static void adjustDrops(WitherSkeleton wither, Collection<ItemEntity> drops) {
        adjustDrops(wither, drops, wither.getRandom().nextFloat() < FRAGMENT_CHANCE);
    }

    /** Adds a fragment if the chance roll succeeded and there's no skull. */
    public static void adjustDrops(WitherSkeleton wither, Collection<ItemEntity> drops, boolean lucky) {
        if (!lucky || drops.stream().anyMatch(d -> d.getItem().is(Items.WITHER_SKELETON_SKULL))) return;
        ItemEntity fragment = new ItemEntity(wither.level(), wither.getX(), wither.getY(), wither.getZ(),
                new ItemStack(FedUpOnionsAdditions.WITHER_SKULL_FRAGMENT.get()));
        fragment.setDefaultPickUpDelay();
        drops.add(fragment);
    }

    // ------------------------------------------------------------------ Nether skeletons

    private static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.NETHER) return;
        if (event.getEntity().getType() != EntityType.SKELETON || !(event.getEntity() instanceof Skeleton skeleton)) return;
        WitherSkeleton wither = toWitherSkeleton(skeleton, level);
        if (wither == null) return;
        event.setCanceled(true);
        // Added on the next tick, not while the level is still adding the skeleton
        level.getServer().execute(() -> level.addFreshEntity(wither));
    }

    /** A wither skeleton in the skeleton's place, wearing and holding the same things. */
    public static WitherSkeleton toWitherSkeleton(Skeleton skeleton, ServerLevel level) {
        WitherSkeleton wither = EntityType.WITHER_SKELETON.create(level);
        if (wither == null) return null;
        wither.moveTo(skeleton.getX(), skeleton.getY(), skeleton.getZ(), skeleton.getYRot(), skeleton.getXRot());
        wither.setYHeadRot(skeleton.getYHeadRot());
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            wither.setItemSlot(slot, skeleton.getItemBySlot(slot).copy()); // a bow switches it to shooting
        }
        if (skeleton.hasCustomName()) wither.setCustomName(skeleton.getCustomName());
        if (skeleton.isPersistenceRequired()) wither.setPersistenceRequired();
        wither.setCanPickUpLoot(skeleton.canPickUpLoot());
        return wither;
    }
}
