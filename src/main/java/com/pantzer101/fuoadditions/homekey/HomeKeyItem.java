package com.pantzer101.fuoadditions.homekey;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Every player has one home, shared by all their keys.
 * Shift-use: set your home to where you are standing.
 * Use (or the keybind while the key is anywhere in your inventory): start a channel, then teleport home.
 */
public class HomeKeyItem extends Item {
    public HomeKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) {
                HomeData.set(serverPlayer,
                        new HomeLocation(GlobalPos.of(level.dimension(), player.blockPosition()), player.getYRot()));
                level.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1f, 1f);
                player.displayClientMessage(Component.translatable("message.fuoadditions.home_key.bound"), true);
            } else {
                HomeKeyChannels.start(serverPlayer);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Glows when the local player has a home set. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return SyncHomePayload.clientHome != null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        HomeLocation home = SyncHomePayload.clientHome;
        if (home == null) {
            tooltip.add(Component.translatable("tooltip.fuoadditions.home_key.unbound").withStyle(ChatFormatting.GRAY));
            return;
        }
        BlockPos pos = home.pos().pos();
        tooltip.add(Component.translatable("tooltip.fuoadditions.home_key.bound",
                pos.getX(), pos.getY(), pos.getZ(), home.pos().dimension().location().toString())
                .withStyle(ChatFormatting.GRAY));
    }
}
