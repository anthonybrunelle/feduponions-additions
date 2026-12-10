package com.pantzer101.fuoadditions.satchel;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Sent from the satchel's station wheel: open this station. The server checks the player really carries it. */
public record OpenStationPayload(String stationId) implements CustomPacketPayload {
    public static final Type<OpenStationPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "open_station"));
    public static final StreamCodec<ByteBuf, OpenStationPayload> STREAM_CODEC =
            ByteBufCodecs.STRING_UTF8.map(OpenStationPayload::new, OpenStationPayload::stationId);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                Station.byId(payload.stationId()).ifPresent(station -> SatchelMenus.open(player, station));
            }
        });
    }
}
