package com.pantzer101.fuoadditions.compat;

import com.pantzer101.fuoadditions.tidestar.TidestarGear;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Unbreakable;
import vectorwing.farmersdelight.common.item.KnifeItem;
import vectorwing.farmersdelight.common.registry.ModItems;

/** Only touched when Farmer's Delight is installed (see {@link FarmersDelightCompat}). */
final class FarmersDelightKnives {
    private FarmersDelightKnives() {}

    /** Like the rest of the Tidestar gear: unbreakable and survives lava. */
    static Item tidestar() {
        return new KnifeItem(TidestarGear.TIER, ModItems.knifeItem(TidestarGear.TIER).fireResistant()
                .component(DataComponents.UNBREAKABLE, new Unbreakable(true)));
    }
}
