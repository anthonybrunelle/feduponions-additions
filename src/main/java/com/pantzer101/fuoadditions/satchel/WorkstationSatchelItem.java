package com.pantzer101.fuoadditions.satchel;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.minecraft.world.inventory.tooltip.TooltipComponent;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class WorkstationSatchelItem extends Item {
    /** Opens the station wheel. Set by the client; does nothing on a dedicated server. */
    public static Runnable openPicker = () -> {};

    public WorkstationSatchelItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (WorkstationSatchel.stations(stack).isEmpty()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.fuoadditions.workstation_satchel.empty").withStyle(ChatFormatting.RED), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide) openPicker.run();
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Right-clicking the satchel in your inventory with an empty cursor opens the wheel. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !other.isEmpty() || slot.container != player.getInventory()) return false;
        if (WorkstationSatchel.stations(stack).isEmpty()) return false;
        if (player.level().isClientSide) openPicker.run();
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Set<Station> stations = WorkstationSatchel.stations(stack);
        if (stations.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.fuoadditions.workstation_satchel.empty").withStyle(ChatFormatting.GRAY));
        } else if (flag.isAdvanced()) {
            // F3+H: names too, under the icons
            for (Station station : Station.alphabetical(stations)) {
                tooltip.add(Component.literal(" ").append(station.blockName()).withStyle(ChatFormatting.GRAY));
            }
        }
    }

    /** The packed stations as a row of icons. */
    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        Set<Station> stations = WorkstationSatchel.stations(stack);
        if (stations.isEmpty()) return Optional.empty();
        return Optional.of(new StationIcons(Station.alphabetical(stations).stream().map(Station::icon).toList()));
    }
}
