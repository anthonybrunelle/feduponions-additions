package com.pantzer101.fuoadditions.homekey;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Where a Home Key is bound: block position, dimension, and the direction the player was facing. */
public record HomeLocation(GlobalPos pos, float yRot) {
    public static final Codec<HomeLocation> CODEC = RecordCodecBuilder.create(i -> i.group(
            GlobalPos.CODEC.fieldOf("pos").forGetter(HomeLocation::pos),
            Codec.FLOAT.fieldOf("y_rot").forGetter(HomeLocation::yRot)
    ).apply(i, HomeLocation::new));

    public static final StreamCodec<ByteBuf, HomeLocation> STREAM_CODEC = StreamCodec.composite(
            GlobalPos.STREAM_CODEC, HomeLocation::pos,
            ByteBufCodecs.FLOAT, HomeLocation::yRot,
            HomeLocation::new);
}
