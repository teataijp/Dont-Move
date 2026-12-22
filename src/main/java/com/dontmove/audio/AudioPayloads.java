package com.dontmove.audio;

import com.dontmove.DontMove;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.UUID;
import java.util.function.Consumer;

/** Server to client only. Pulses are unicast to the one alien that heard them. */
public final class AudioPayloads {
    private AudioPayloads() {}

    /** A living player heard by this alien: track the entity for so many ticks. Zero ticks ends it (the source died). */
    public record Pulse(int entity, int ticks) implements CustomPacketPayload {
        public static final Type<Pulse> TYPE = new Type<>(DontMove.id("audio/pulse"));
        static final StreamCodec<RegistryFriendlyByteBuf, Pulse> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Pulse::entity, ByteBufCodecs.VAR_INT, Pulse::ticks, Pulse::new);
        @Override public Type<Pulse> type() { return TYPE; }
    }

    /** Something made a noise at a place. Deliberately has no field that could name anyone. */
    public record Disturbance(float x, float y, float z, int ticks) implements CustomPacketPayload {
        public static final Type<Disturbance> TYPE = new Type<>(DontMove.id("audio/disturbance"));
        static final StreamCodec<RegistryFriendlyByteBuf, Disturbance> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Disturbance::x, ByteBufCodecs.FLOAT, Disturbance::y,
                ByteBufCodecs.FLOAT, Disturbance::z, ByteBufCodecs.VAR_INT, Disturbance::ticks, Disturbance::new);
        @Override public Type<Disturbance> type() { return TYPE; }
    }

    /** Drop everything buffered from this speaker that is older than the epoch. */
    public record VoiceCut(UUID speaker, int epoch) implements CustomPacketPayload {
        public static final Type<VoiceCut> TYPE = new Type<>(DontMove.id("audio/voice_cut"));
        static final StreamCodec<RegistryFriendlyByteBuf, VoiceCut> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, VoiceCut::speaker, ByteBufCodecs.VAR_INT, VoiceCut::epoch, VoiceCut::new);
        @Override public Type<VoiceCut> type() { return TYPE; }
    }

    /** The station address system reads corporate message number line. */
    public record Announce(int line) implements CustomPacketPayload {
        public static final Type<Announce> TYPE = new Type<>(DontMove.id("audio/announce"));
        static final StreamCodec<RegistryFriendlyByteBuf, Announce> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Announce::line, Announce::new);
        @Override public Type<Announce> type() { return TYPE; }
    }

    /** Set by the client module. Handlers run on the client main thread. */
    public static Consumer<CustomPacketPayload> client = p -> {};

    static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToClient(Pulse.TYPE, Pulse.CODEC, (p, c) -> client.accept(p));
        r.playToClient(Disturbance.TYPE, Disturbance.CODEC, (p, c) -> client.accept(p));
        r.playToClient(VoiceCut.TYPE, VoiceCut.CODEC, (p, c) -> client.accept(p));
        r.playToClient(Announce.TYPE, Announce.CODEC, (p, c) -> client.accept(p));
    }
}
