package com.pantzer101.fuoadditions.tidestar;

import java.util.EnumMap;
import java.util.List;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Tidestar armor and tools: one step above netherite, made by upgrading netherite gear in a smithing table
 * with a Tidestar Upgrade Template and a Tidestar Ingot (the template is found in bunkers).
 *
 * <pre>
 *               netherite   tidestar
 * armor         3/8/6/3     4/9/7/4      (helmet/chest/legs/boots)
 * toughness     3           4
 * knockback res 0.1         0.15
 * durability    x37 / 2031  unbreakable  (the durability values below are still required, but never get used up)
 * mining speed  9           11
 * damage bonus  4           6            (sword 8 -> 10, axe 10 -> 12, pickaxe 6 -> 8, shovel 6.5 -> 8.5)
 * enchantability 15         18           (tools and armor)
 * </pre>
 */
public final class TidestarGear {
    private TidestarGear() {}

    private static final String MODID = FedUpOnionsAdditions.MODID;
    private static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, MODID);
    private static final DeferredRegister.Items ITEMS = FedUpOnionsAdditions.ITEMS;

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ARMOR_MATERIAL = ARMOR_MATERIALS.register("tidestar", () -> new ArmorMaterial(
            Util.make(new EnumMap<>(ArmorItem.Type.class), defense -> {
                defense.put(ArmorItem.Type.BOOTS, 4);
                defense.put(ArmorItem.Type.LEGGINGS, 7);
                defense.put(ArmorItem.Type.CHESTPLATE, 9);
                defense.put(ArmorItem.Type.HELMET, 4);
                defense.put(ArmorItem.Type.BODY, 13);
            }),
            18,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            () -> Ingredient.of(FedUpOnionsAdditions.TIDESTAR_INGOT.get()),
            List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(MODID, "tidestar"))),
            4.0f,
            0.15f));
    private static final int ARMOR_DURABILITY = 45;

    public static final Tier TIER = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2600, 11.0f, 6.0f, 18,
            () -> Ingredient.of(FedUpOnionsAdditions.TIDESTAR_INGOT.get()));

    public static final DeferredItem<TidestarArmorItem> HELMET = armor("tidestar_helmet", ArmorItem.Type.HELMET);
    public static final DeferredItem<TidestarArmorItem> CHESTPLATE = armor("tidestar_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<TidestarArmorItem> LEGGINGS = armor("tidestar_leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<TidestarArmorItem> BOOTS = armor("tidestar_boots", ArmorItem.Type.BOOTS);

    // Same attack/speed modifiers as the netherite tools; the tier adds two more damage
    public static final DeferredItem<TidestarSwordItem> SWORD = ITEMS.register("tidestar_sword",
            () -> new TidestarSwordItem(TIER, tool().attributes(SwordItem.createAttributes(TIER, 3, -2.4f))));
    public static final DeferredItem<PickaxeItem> PICKAXE = ITEMS.register("tidestar_pickaxe",
            () -> new PickaxeItem(TIER, tool().attributes(PickaxeItem.createAttributes(TIER, 1.0f, -2.8f))));
    public static final DeferredItem<AxeItem> AXE = ITEMS.register("tidestar_axe",
            () -> new AxeItem(TIER, tool().attributes(AxeItem.createAttributes(TIER, 5.0f, -3.0f))));
    public static final DeferredItem<ShovelItem> SHOVEL = ITEMS.register("tidestar_shovel",
            () -> new ShovelItem(TIER, tool().attributes(ShovelItem.createAttributes(TIER, 1.5f, -3.0f))));
    public static final DeferredItem<HoeItem> HOE = ITEMS.register("tidestar_hoe",
            () -> new HoeItem(TIER, tool().attributes(HoeItem.createAttributes(TIER, -6.0f, 0.0f)))); // 1 damage, like every hoe

    public static final DeferredItem<SmithingTemplateItem> UPGRADE_TEMPLATE = ITEMS.register("tidestar_upgrade_smithing_template",
            () -> new SmithingTemplateItem(
                    description("smithing_template.tidestar_upgrade.applies_to", ChatFormatting.BLUE),
                    description("smithing_template.tidestar_upgrade.ingredients", ChatFormatting.BLUE),
                    Component.translatable(Util.makeDescriptionId("upgrade", ResourceLocation.fromNamespaceAndPath(MODID, "tidestar_upgrade")))
                            .withStyle(ChatFormatting.GRAY),
                    description("smithing_template.tidestar_upgrade.base_slot_description", null),
                    description("smithing_template.tidestar_upgrade.additions_slot_description", null),
                    List.of(emptySlot("empty_armor_slot_helmet"), emptySlot("empty_slot_sword"), emptySlot("empty_armor_slot_chestplate"),
                            emptySlot("empty_slot_pickaxe"), emptySlot("empty_armor_slot_leggings"), emptySlot("empty_slot_axe"),
                            emptySlot("empty_armor_slot_boots"), emptySlot("empty_slot_hoe"), emptySlot("empty_slot_shovel")),
                    List.of(emptySlot("empty_slot_ingot"))));

    public static void register(IEventBus modEventBus) {
        ARMOR_MATERIALS.register(modEventBus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(TidestarSwordItem::onLevelTick); // rolls Tidal Waves outward
    }

    private static DeferredItem<TidestarArmorItem> armor(String name, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new TidestarArmorItem(ARMOR_MATERIAL, type,
                new Item.Properties().durability(type.getDurability(ARMOR_DURABILITY)).fireResistant()
                        .component(DataComponents.UNBREAKABLE, new Unbreakable(true))));
    }

    /** Tidestar gear never wears out; the tooltip says "Unbreakable". */
    private static Item.Properties tool() {
        return new Item.Properties().fireResistant().component(DataComponents.UNBREAKABLE, new Unbreakable(true));
    }

    private static Component description(String key, ChatFormatting style) {
        var text = Component.translatable(Util.makeDescriptionId("item", ResourceLocation.fromNamespaceAndPath(MODID, key)));
        return style == null ? text : text.withStyle(style);
    }

    private static ResourceLocation emptySlot(String sprite) {
        return ResourceLocation.withDefaultNamespace("item/" + sprite);
    }
}
