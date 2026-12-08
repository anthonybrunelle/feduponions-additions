package com.pantzer101.fuoadditions.homekey;

import java.util.Optional;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: the player's current home, so key tooltips can show it. */
public record SyncHomePayload(Optional<HomeLocation> home) implements CustomPacketPayload {
    public static final Type<SyncHomePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "sync_home"));
    public static final StreamCodec<ByteBuf, SyncHomePayload> STREAM_CODEC =
            ByteBufCodecs.optional(HomeLocation.STREAM_CODEC).map(SyncHomePayload::new, SyncHomePayload::home);

    /** The local player's home on the client. Null when unset. */
    public static volatile HomeLocation clientHome;

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
