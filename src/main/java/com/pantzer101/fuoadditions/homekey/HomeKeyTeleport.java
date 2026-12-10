package com.pantzer101.fuoadditions.homekey;

import com.pantzer101.fuoadditions.ServerConfig;
import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Teleports a player to their home. */
public final class HomeKeyTeleport {
    private HomeKeyTeleport() {}

    /** Checks that the player can go home right now. Sends them a message and returns false if not. */
    public static boolean canStart(ServerPlayer player) {
        HomeLocation home = HomeData.get(player).orElse(null);
        if (home == null) {
            player.displayClientMessage(Component.translatable("message.fuoadditions.home_key.unbound").withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (player.getCooldowns().isOnCooldown(FedUpOnionsAdditions.HOME_KEY.get())) {
            int total = ServerConfig.HOME_KEY_COOLDOWN_SECONDS.getAsInt() * 20;
            int seconds = (int) Math.ceil(player.getCooldowns().getCooldownPercent(FedUpOnionsAdditions.HOME_KEY.get(), 0f) * total / 20.0);
            player.displayClientMessage(Component.translatable("message.fuoadditions.home_key.cooldown").withStyle(ChatFormatting.RED)
                    .append(Component.literal(" " + seconds + "s").withStyle(ChatFormatting.GRAY)), true);
            return false;
        }
        if (!ServerConfig.HOME_KEY_CROSS_DIMENSION.getAsBoolean() && !home.pos().dimension().equals(player.level().dimension())) {
            player.displayClientMessage(Component.translatable("message.fuoadditions.home_key.wrong_dimension").withStyle(ChatFormatting.RED), true);
            return false;
        }
        return true;
    }

    /** Teleports the player home. Returns true on success. */
    public static boolean teleport(ServerPlayer player) {
        if (!canStart(player)) return false;

        HomeLocation home = HomeData.get(player).orElseThrow();
        ServerLevel target = player.server.getLevel(home.pos().dimension());
        if (target == null) {
            player.displayClientMessage(Component.translatable("message.fuoadditions.home_key.missing_dimension").withStyle(ChatFormatting.RED), true);
            return false;
        }

        BlockPos pos = home.pos().pos();
        if (!isClear(target, pos) || !isClear(target, pos.above())) {
            player.displayClientMessage(Component.translatable("message.fuoadditions.home_key.blocked").withStyle(ChatFormatting.RED), true);
            return false;
        }

        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 1f);
        player.stopRiding();
        player.teleportTo(target, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, home.yRot(), player.getXRot());
        player.resetFallDistance();
        target.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 1f);

        int cooldownTicks = ServerConfig.HOME_KEY_COOLDOWN_SECONDS.getAsInt() * 20;
        if (cooldownTicks > 0) {
            player.getCooldowns().addCooldown(FedUpOnionsAdditions.HOME_KEY.get(), cooldownTicks);
        }
        return true;
    }

    private static boolean isClear(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    public static int channelTicks() {
        return ServerConfig.HOME_KEY_CHANNEL_SECONDS.getAsInt() * 20;
    }
}
