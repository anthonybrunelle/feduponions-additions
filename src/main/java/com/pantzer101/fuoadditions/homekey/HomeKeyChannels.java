package com.pantzer101.fuoadditions.homekey;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * The one Home Key channel, used both when the key is right-clicked in hand and when the
 * keybind is pressed. Moving or taking damage cancels it. The key can be anywhere in the
 * player's inventory or Curios slots.
 */
@EventBusSubscriber(modid = FedUpOnionsAdditions.MODID)
public final class HomeKeyChannels {
    private static final double MAX_MOVE_SQR = 0.5 * 0.5;
    private static final Map<UUID, Channel> CHANNELS = new HashMap<>();

    private record Channel(Vec3 start, int[] ticks) {}

    private HomeKeyChannels() {}

    public static void start(ServerPlayer player) {
        if (CHANNELS.containsKey(player.getUUID())) return;

        if (!hasKey(player) || !HomeKeyTeleport.canStart(player)) return;

        CHANNELS.put(player.getUUID(), new Channel(player.position(), new int[] {0}));
        player.displayClientMessage(progress(0), true);
    }

    /** True if the player carries a Home Key anywhere: inventory, offhand, or Curios slots. */
    private static boolean hasKey(ServerPlayer player) {
        HomeKeyItem key = FedUpOnionsAdditions.HOME_KEY.get();
        if (player.getInventory().contains(stack -> stack.is(key))) return true;
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inv -> inv.findFirstCurio(stack -> stack.is(key)))
                .isPresent();
    }

    private static void cancel(ServerPlayer player, String reasonKey) {
        if (CHANNELS.remove(player.getUUID()) != null) {
            player.displayClientMessage(Component.translatable(reasonKey).withStyle(ChatFormatting.RED), true);
        }
    }

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Channel channel = CHANNELS.get(player.getUUID());
        if (channel == null) return;

        if (player.position().distanceToSqr(channel.start()) > MAX_MOVE_SQR) {
            cancel(player, "message.fuoadditions.home_key.cancelled_moved");
            return;
        }

        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(), 4, 0.4, 0.6, 0.4, 0.5);
        }

        int ticks = ++channel.ticks()[0];
        if (ticks < HomeKeyTeleport.channelTicks()) {
            if (ticks % 2 == 0) player.displayClientMessage(progress(ticks), true);
            return;
        }

        CHANNELS.remove(player.getUUID());
        if (hasKey(player)) {
            HomeKeyTeleport.teleport(player);
        }
    }

    /** "Returning home... ■■■■■□□□□□": fills up as the channel goes. */
    static Component progress(int ticks) {
        int segments = 10;
        int filled = Math.min(segments, Math.round(segments * (float) ticks / HomeKeyTeleport.channelTicks()));
        return Component.translatable("message.fuoadditions.home_key.channeling")
                .append(Component.literal(" " + "■".repeat(filled)).withStyle(ChatFormatting.AQUA))
                .append(Component.literal("■".repeat(segments - filled)).withStyle(ChatFormatting.DARK_GRAY));
    }

    @SubscribeEvent
    static void onDamage(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0) {
            cancel(player, "message.fuoadditions.home_key.cancelled_hurt");
        }
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CHANNELS.remove(event.getEntity().getUUID());
    }
}
