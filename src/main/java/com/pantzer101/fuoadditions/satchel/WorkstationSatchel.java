package com.pantzer101.fuoadditions.satchel;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

/**
 * The Workstation Satchel: a bag of workstations. It starts empty; crafting it with a crafting table, anvil, etc.
 * packs that station in. Open it by using it, right-clicking it in the inventory, or with a key while it's in its
 * Curios slot, then pick a station from the wheel.
 */
public final class WorkstationSatchel {
    private WorkstationSatchel() {}

    private static final String MODID = FedUpOnionsAdditions.MODID;
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MODID);

    /** Ids of the stations packed in a satchel. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<String>>> STATIONS =
            FedUpOnionsAdditions.DATA_COMPONENTS.registerComponentType("satchel_stations", builder -> builder
                    .persistent(Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())));

    public static final DeferredItem<WorkstationSatchelItem> SATCHEL = FedUpOnionsAdditions.ITEMS.registerItem("workstation_satchel",
            WorkstationSatchelItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<SatchelInstallRecipe>> INSTALL_RECIPE =
            RECIPE_SERIALIZERS.register("satchel_add_station", () -> new SimpleCraftingRecipeSerializer<>(SatchelInstallRecipe::new));

    /** Call before ITEMS is registered: loading this class adds the satchel to it. */
    public static void register(IEventBus modEventBus) {
        RECIPE_SERIALIZERS.register(modEventBus);
        modEventBus.addListener(OpenStationPayload::register);
    }

    /** The stations packed in this satchel that can be used right now. */
    public static Set<Station> stations(ItemStack stack) {
        Set<Station> stations = EnumSet.noneOf(Station.class);
        for (String id : packedIds(stack)) {
            Station.byId(id).filter(Station::usable).ifPresent(stations::add);
        }
        return stations;
    }

    /** True if the station is packed in, even if it can't be used right now. */
    public static boolean hasPacked(ItemStack stack, Station station) {
        return packedIds(stack).contains(station.id());
    }

    private static List<String> packedIds(ItemStack stack) {
        return stack.getOrDefault(STATIONS.get(), List.<String>of());
    }

    /**
     * A copy of the satchel with one more station. Stations that are disabled or whose mod was removed stay packed
     * in, so they come back if they're turned on again.
     */
    public static ItemStack withStation(ItemStack stack, Station station) {
        List<String> ids = new ArrayList<>(packedIds(stack));
        if (!ids.contains(station.id())) ids.add(station.id());
        ItemStack copy = stack.copyWithCount(1);
        copy.set(STATIONS.get(), List.copyOf(ids));
        return copy;
    }

    /** Every station in every satchel the player carries: inventory, hands, and Curios slots. */
    public static Set<Station> carried(Player player) {
        Set<Station> stations = EnumSet.noneOf(Station.class);
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(SATCHEL.get())) stations.addAll(stations(stack));
        }
        CuriosApi.getCuriosInventory(player).ifPresent(curios -> {
            for (SlotResult slot : curios.findCurios(stack -> stack.is(SATCHEL.get()))) {
                stations.addAll(stations(slot.stack()));
            }
        });
        return stations;
    }

    /** The stations in the satchel(s) worn in Curios slots: what the key opens. */
    public static Set<Station> worn(Player player) {
        Set<Station> stations = EnumSet.noneOf(Station.class);
        CuriosApi.getCuriosInventory(player).ifPresent(curios -> {
            for (SlotResult slot : curios.findCurios(stack -> stack.is(SATCHEL.get()))) {
                stations.addAll(stations(slot.stack()));
            }
        });
        return stations;
    }

    /** True if the satchel is worn in a Curios slot, so the key can open it. */
    public static boolean wornInCurios(Player player) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(curios -> curios.findFirstCurio(stack -> stack.is(SATCHEL.get())))
                .isPresent();
    }
}
