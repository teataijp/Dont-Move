package com.dontmove.station;

import com.dontmove.DontMove;
import com.dontmove.api.Net;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Shared time base for all machinery: game time since the last reset. Both sides evaluate the same cycles from it. */
public final class MachineClock {
    static volatile long serverEpoch, clientEpoch;
    private MachineClock() {}

    public static long now(Level l) { return l.getGameTime() - (l.isClientSide ? clientEpoch : serverEpoch); }

    static void restart(ServerLevel l) { serverEpoch = l.getGameTime(); Net.level(l, new Epoch(serverEpoch)); }

    public record Epoch(long time) implements CustomPacketPayload {
        public static final Type<Epoch> TYPE = new Type<>(DontMove.id("station/clock"));
        public static final StreamCodec<ByteBuf, Epoch> CODEC = ByteBufCodecs.VAR_LONG.map(Epoch::new, Epoch::time);
        @Override public Type<Epoch> type() { return TYPE; }
    }
}
