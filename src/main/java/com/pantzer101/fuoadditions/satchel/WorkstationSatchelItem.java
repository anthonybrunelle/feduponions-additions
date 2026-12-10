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
    /** Opens the station wheel for this satchel. Set by the client; does nothing on a dedicated server. */
    public static java.util.function.Consumer<ItemStack> openPicker = stack -> {};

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
        if (level.isClientSide) openPicker.accept(stack);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Sneak-use on a station block in the world: picks the block up and packs it in. */
    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isSecondaryUseActive()) return net.minecraft.world.InteractionResult.PASS;
        Level level = context.getLevel();
        var pos = context.getClickedPos();
        var state = level.getBlockState(pos);
        Station station = Station.installedBy(new ItemStack(state.getBlock())).orElse(null);
        ItemStack satchel = context.getItemInHand();
        if (station == null || !station.usable() || WorkstationSatchel.hasPacked(satchel, station)) return net.minecraft.world.InteractionResult.PASS;
        if (state.getDestroySpeed(level, pos) < 0 || !player.mayUseItemAt(pos, context.getClickedFace(), satchel)) {
            return net.minecraft.world.InteractionResult.FAIL;
        }

        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            // Claim and protection mods get their say, like any block break
            if (net.neoforged.neoforge.common.CommonHooks.fireBlockBreak(level, serverPlayer.gameMode.getGameModeForPlayer(), serverPlayer, pos, state).isCanceled()) {
                return net.minecraft.world.InteractionResult.FAIL;
            }
            level.destroyBlock(pos, false, player);
            player.setItemInHand(context.getHand(), WorkstationSatchel.withStation(satchel, station));
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BUNDLE_INSERT, net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 0.8f);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Right-clicking the satchel in your inventory with an empty cursor opens the wheel. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !other.isEmpty() || slot.container != player.getInventory()) return false;
        if (WorkstationSatchel.stations(stack).isEmpty()) return false;
        if (player.level().isClientSide) openPicker.accept(stack);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Set<Station> stations = WorkstationSatchel.stations(stack);
        if (flag.isAdvanced()) {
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
