package com.pantzer101.fuoadditions.satchel;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.pantzer101.fuoadditions.ServerConfig;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;

/**
 * A workstation that can be packed into a Workstation Satchel, by crafting the satchel with one of its blocks.
 * Blocks are named by id so stations from optional mods (Chipped) only exist when that mod is installed.
 */
public enum Station {
    CRAFTING("crafting", "container.crafting", "minecraft:crafting_table"),
    ANVIL("anvil", "container.repair", "minecraft:anvil", "minecraft:chipped_anvil", "minecraft:damaged_anvil"),
    SMITHING("smithing", "container.upgrade", "minecraft:smithing_table"),
    STONECUTTER("stonecutter", "container.stonecutter", "minecraft:stonecutter"),
    GRINDSTONE("grindstone", "container.grindstone_title", "minecraft:grindstone"),
    LOOM("loom", "container.loom", "minecraft:loom"),
    CARTOGRAPHY("cartography", "container.cartography_table", "minecraft:cartography_table"),
    ENDER_CHEST("ender_chest", "container.enderchest", "minecraft:ender_chest"),
    // Chipped: every one of its benches opens the same workbench, so any of them packs it in
    CHIPPED("chipped", "station.fuoadditions.chipped", "chipped:botanist_workbench", "chipped:glassblower",
            "chipped:carpenters_table", "chipped:loom_table", "chipped:mason_table", "chipped:alchemy_bench", "chipped:tinkering_table"),
    SAWMILL("sawmill", "container.sawmill.sawmill", "sawmill:sawmill");

    private final String id;
    private final String titleKey;
    private final List<ResourceLocation> items;

    Station(String id, String titleKey, String... items) {
        this.id = id;
        this.titleKey = titleKey;
        this.items = List.of(items).stream().map(ResourceLocation::parse).toList();
    }

    public String id() {
        return id;
    }

    /** False when the station's mod isn't installed: it can't be packed in, shown, or opened. */
    public boolean available() {
        return ModList.get().isLoaded(items.get(0).getNamespace());
    }

    /** Its mod is installed and the server config doesn't disable it. */
    public boolean usable() {
        return available() && !ServerConfig.stationDisabled(this);
    }

    /** The screen title, e.g. "Crafting". */
    public Component title() {
        return Component.translatable(titleKey);
    }

    /** What the tooltip and wheel call it, e.g. "Crafting Table". */
    public Component blockName() {
        return this == CHIPPED ? title() : icon().getHoverName();
    }

    /** What the wheel shows for it. */
    public ItemStack icon() {
        return new ItemStack(item(items.get(0)));
    }

    private static Item item(ResourceLocation id) {
        return BuiltInRegistries.ITEM.getOptional(id).orElse(Items.BARRIER);
    }

    /** The stations sorted A-Z by the name the player sees (in their language). */
    public static List<Station> alphabetical(Collection<Station> stations) {
        return stations.stream()
                .sorted(Comparator.comparing((Station station) -> station.blockName().getString(), String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public static Optional<Station> byId(String id) {
        for (Station station : values()) {
            if (station.id.equals(id)) return Optional.of(station);
        }
        return Optional.empty();
    }

    /** The station a block item packs in, if any. */
    public static Optional<Station> installedBy(ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        for (Station station : values()) {
            if (station.items.contains(id)) return Optional.of(station);
        }
        return Optional.empty();
    }
}
