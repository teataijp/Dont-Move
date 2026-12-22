package com.dontmove.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * Server-only identity and remaining ammunition of one item instance. Vanilla sends item components to other players with
 * held equipment, so the network form is deliberately empty: every client only ever sees HIDDEN.
 */
public record Secret(int serial, int ammo) {
    public static final Secret HIDDEN = new Secret(0, -1);
    public static final Codec<Secret> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("s").forGetter(Secret::serial), Codec.INT.fieldOf("a").forGetter(Secret::ammo)).apply(i, Secret::new));
    public static final StreamCodec<ByteBuf, Secret> STREAM = StreamCodec.of((b, s) -> {}, b -> HIDDEN);
}
