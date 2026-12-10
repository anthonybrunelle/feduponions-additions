package com.pantzer101.fuoadditions.compat;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.world.item.Item;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Farmer's Delight support: the Tidestar knife. It only exists when Farmer's Delight is installed;
 * the knife class lives in {@link FarmersDelightKnives}, which is never loaded without it.
 * (The Sprinkler also speeds up its crops, through the fuoadditions:sprinkler_boosted block tag.)
 */
public final class FarmersDelightCompat {
    private FarmersDelightCompat() {}

    public static final String MODID = "farmersdelight";

    /** Null when Farmer's Delight isn't installed. */
    public static DeferredItem<Item> TIDESTAR_KNIFE;

    public static boolean loaded() {
        return ModList.get().isLoaded(MODID);
    }

    /** Call before FedUpOnionsAdditions.ITEMS is registered. */
    public static void register() {
        if (!loaded()) return;
        TIDESTAR_KNIFE = FedUpOnionsAdditions.ITEMS.register("tidestar_knife", FarmersDelightKnives::tidestar);
    }
}
