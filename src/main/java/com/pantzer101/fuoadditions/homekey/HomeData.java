package com.pantzer101.fuoadditions.homekey;

import java.util.Optional;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Each player has at most one home, stored on the player (survives death) and synced to their client. */
@EventBusSubscriber(modid = FedUpOnionsAdditions.MODID)
public final class HomeData {
    private HomeData() {}

    public static Optional<HomeLocation> get(ServerPlayer player) {
        return player.getExistingData(FedUpOnionsAdditions.HOME);
    }

    public static void set(ServerPlayer player, HomeLocation home) {
        player.setData(FedUpOnionsAdditions.HOME, home);
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncHomePayload(get(player)));
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }
}
