package com.pantzer101.fuoadditions.compat;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;
import com.pantzer101.fuoadditions.tidestar.TidestarGear;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;
import vectorwing.farmersdelight.common.item.KnifeItem;
import vectorwing.farmersdelight.common.registry.ModItems;

/** Only touched when Farmer's Delight is installed (see {@link FarmersDelightCompat}). */
final class FarmersDelightKnives {
    private FarmersDelightKnives() {}

    /** Between iron and diamond: iron's mining level, longer lasting and a bit faster and sharper. */
    static final Tier SEA_METAL = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 750, 7.0f, 2.5f, 16,
            () -> Ingredient.of(FedUpOnionsAdditions.SEA_METAL_INGOT.get()));

    static Item seaMetal() {
        return new KnifeItem(SEA_METAL, ModItems.knifeItem(SEA_METAL));
    }

    /** Like the rest of the Tidestar gear: unbreakable and survives lava. */
    static Item tidestar() {
        return new KnifeItem(TidestarGear.TIER, ModItems.knifeItem(TidestarGear.TIER).fireResistant()
                .component(DataComponents.UNBREAKABLE, new Unbreakable(true)));
    }
}
