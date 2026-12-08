package com.pantzer101.fuoadditions.homekey;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Sent from client to server when the Home Key keybind is pressed. */
public record UseHomeKeyPayload() implements CustomPacketPayload {
    public static final UseHomeKeyPayload INSTANCE = new UseHomeKeyPayload();
    public static final Type<UseHomeKeyPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "use_home_key"));
    public static final StreamCodec<ByteBuf, UseHomeKeyPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Registers all Home Key packets. */
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(TYPE, STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                HomeKeyChannels.start(player);
            }
        });
        registrar.playToClient(SyncHomePayload.TYPE, SyncHomePayload.STREAM_CODEC,
                (payload, context) -> SyncHomePayload.clientHome = payload.home().orElse(null));
    }
}
