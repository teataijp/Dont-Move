package com.dontmove.alien;

import com.dontmove.DontMove;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.joml.Vector3d;

import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** All payloads of the alien module. Everything public describes the visible body only; roles never appear here. */
public final class AlienNet {
    /** Set by the client entry point; a dedicated server keeps the no-op. */
    public static Consumer<CustomPacketPayload> client = p -> {};

    public static final UUID NOBODY = new UUID(0, 0);

    public enum Act { CLAW_RIGHT, CLAW_LEFT, LUNGE, STAB, SWEEP, GRAB, THROW, LISTEN, LISTEN_END, STAGGER, HURT, LAND, RECOVER, TAIL_OUT, CANCEL }
    public enum Ask { MORPH, VENT, CLAW, LUNGE, STAB, SWEEP, GRAB, LISTEN, SURFACE }

    public record FormMsg(UUID id, byte form, byte age) implements CustomPacketPayload {
        static final Type<FormMsg> TYPE = msg("form");
        static final StreamCodec<RegistryFriendlyByteBuf, FormMsg> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeUUID(m.id); b.writeByte(m.form); b.writeByte(m.age); }, b -> new FormMsg(b.readUUID(), b.readByte(), b.readByte()));
        @Override public Type<FormMsg> type() { return TYPE; }
    }

    /** mode: 0 free, 1 surface, 2 vent. pos is the feet position; snap asks the owner to accept it. */
    public record MotionMsg(UUID id, byte mode, Vec3 pos, float ux, float uy, float uz, float hx, float hy, float hz, boolean snap) implements CustomPacketPayload {
        static final Type<MotionMsg> TYPE = msg("motion");
        static final StreamCodec<RegistryFriendlyByteBuf, MotionMsg> CODEC = CustomPacketPayload.codec((m, b) -> {
            b.writeUUID(m.id); b.writeByte(m.mode); b.writeVec3(m.pos);
            b.writeFloat(m.ux); b.writeFloat(m.uy); b.writeFloat(m.uz); b.writeFloat(m.hx); b.writeFloat(m.hy); b.writeFloat(m.hz); b.writeBoolean(m.snap);
        }, b -> new MotionMsg(b.readUUID(), b.readByte(), b.readVec3(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readBoolean()));
        static MotionMsg of(UUID id, int mode, Vec3 pos, Vector3d up, Vector3d h, boolean snap) {
            return new MotionMsg(id, (byte) mode, pos, (float) up.x, (float) up.y, (float) up.z, (float) h.x, (float) h.y, (float) h.z, snap);
        }
        @Override public Type<MotionMsg> type() { return TYPE; }
    }

    public record ActMsg(UUID id, byte act) implements CustomPacketPayload {
        static final Type<ActMsg> TYPE = msg("act");
        static final StreamCodec<RegistryFriendlyByteBuf, ActMsg> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeUUID(m.id); b.writeByte(m.act); }, b -> new ActMsg(b.readUUID(), b.readByte()));
        @Override public Type<ActMsg> type() { return TYPE; }
    }

    /** alien is NOBODY when the victim is released. */
    public record CaptureMsg(UUID victim, UUID alien) implements CustomPacketPayload {
        static final Type<CaptureMsg> TYPE = msg("capture");
        static final StreamCodec<RegistryFriendlyByteBuf, CaptureMsg> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeUUID(m.victim); b.writeUUID(m.alien); }, b -> new CaptureMsg(b.readUUID(), b.readUUID()));
        @Override public Type<CaptureMsg> type() { return TYPE; }
    }

    public record PathMsg(UUID id, VentPath path) implements CustomPacketPayload {
        static final Type<PathMsg> TYPE = msg("path");
        static final StreamCodec<RegistryFriendlyByteBuf, PathMsg> CODEC = CustomPacketPayload.codec((m, b) -> {
            b.writeUUID(m.id); b.writeEnum(m.path.kind()); b.writeVarInt(m.path.vent()); b.writeVec3(m.path.from()); b.writeVec3(m.path.to()); b.writeVarInt(m.path.ticks()); b.writeVarInt(m.path.climb()); b.writeVec3(m.path.rim()); b.writeFloat(m.path.yaw()); b.writeFloat(m.path.hang());
        }, b -> new PathMsg(b.readUUID(), new VentPath(b.readEnum(VentPath.Kind.class), b.readVarInt(), b.readVec3(), b.readVec3(), b.readVarInt(), b.readVarInt(), b.readVec3(), b.readFloat(), b.readFloat())));
        @Override public Type<PathMsg> type() { return TYPE; }
    }

    /** Escape meter, to the two people involved. */
    public record MeterMsg(short progress, byte last) implements CustomPacketPayload {
        static final Type<MeterMsg> TYPE = msg("meter");
        static final StreamCodec<RegistryFriendlyByteBuf, MeterMsg> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeShort(m.progress); b.writeByte(m.last); }, b -> new MeterMsg(b.readShort(), b.readByte()));
        @Override public Type<MeterMsg> type() { return TYPE; }
    }

    /** Remaining ticks, private to the alien: lunge, grab, stab, sweep, listen, morph or revert. denied marks a refused request. */
    public record TimersMsg(int[] left, boolean denied) implements CustomPacketPayload {
        static final Type<TimersMsg> TYPE = msg("timers");
        static final StreamCodec<RegistryFriendlyByteBuf, TimersMsg> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeVarIntArray(m.left); b.writeBoolean(m.denied); }, b -> new TimersMsg(b.readVarIntArray(8), b.readBoolean()));
        @Override public Type<TimersMsg> type() { return TYPE; }
    }

    public record AskMsg(int round, byte ask, float yaw, float pitch) implements CustomPacketPayload {
        public static final Type<AskMsg> TYPE = msg("ask");
        static final StreamCodec<RegistryFriendlyByteBuf, AskMsg> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeVarInt(m.round); b.writeByte(m.ask); b.writeFloat(m.yaw); b.writeFloat(m.pitch); }, b -> new AskMsg(b.readVarInt(), b.readByte(), b.readFloat(), b.readFloat()));
        public AskMsg(int round, Ask ask, float yaw, float pitch) { this(round, (byte) ask.ordinal(), yaw, pitch); }
        @Override public Type<AskMsg> type() { return TYPE; }
    }

    /** One client tick of surface movement: the input, plus where the client believes it ended up. */
    public record StepMsg(int round, float hx, float hy, float hz, float f, float s, boolean run, Vec3 claim) implements CustomPacketPayload {
        public static final Type<StepMsg> TYPE = msg("step");
        static final StreamCodec<RegistryFriendlyByteBuf, StepMsg> CODEC = CustomPacketPayload.codec((m, b) -> {
            b.writeVarInt(m.round); b.writeFloat(m.hx); b.writeFloat(m.hy); b.writeFloat(m.hz); b.writeFloat(m.f); b.writeFloat(m.s); b.writeBoolean(m.run); b.writeVec3(m.claim);
        }, b -> new StepMsg(b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readBoolean(), b.readVec3()));
        @Override public Type<StepMsg> type() { return TYPE; }
    }

    public record StrainMsg(int round, byte side) implements CustomPacketPayload {
        public static final Type<StrainMsg> TYPE = msg("strain");
        static final StreamCodec<RegistryFriendlyByteBuf, StrainMsg> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeVarInt(m.round); b.writeByte(m.side); }, b -> new StrainMsg(b.readVarInt(), b.readByte()));
        @Override public Type<StrainMsg> type() { return TYPE; }
    }

    private AlienNet() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> msg(String n) { return new CustomPacketPayload.Type<>(DontMove.id("alien/" + n)); }

    static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToClient(FormMsg.TYPE, FormMsg.CODEC, (m, x) -> x.enqueueWork(() -> client.accept(m)));
        r.playToClient(MotionMsg.TYPE, MotionMsg.CODEC, (m, x) -> x.enqueueWork(() -> client.accept(m)));
        r.playToClient(ActMsg.TYPE, ActMsg.CODEC, (m, x) -> x.enqueueWork(() -> client.accept(m)));
        r.playToClient(CaptureMsg.TYPE, CaptureMsg.CODEC, (m, x) -> x.enqueueWork(() -> client.accept(m)));
        r.playToClient(PathMsg.TYPE, PathMsg.CODEC, (m, x) -> x.enqueueWork(() -> client.accept(m)));
        r.playToClient(MeterMsg.TYPE, MeterMsg.CODEC, (m, x) -> x.enqueueWork(() -> client.accept(m)));
        r.playToClient(TimersMsg.TYPE, TimersMsg.CODEC, (m, x) -> x.enqueueWork(() -> client.accept(m)));
        r.playToServer(AskMsg.TYPE, AskMsg.CODEC, (m, x) -> serve(x, m, AlienServer.INSTANCE::ask));
        r.playToServer(StepMsg.TYPE, StepMsg.CODEC, (m, x) -> serve(x, m, AlienServer.INSTANCE::step));
        r.playToServer(StrainMsg.TYPE, StrainMsg.CODEC, (m, x) -> serve(x, m, AlienServer.INSTANCE::strain));
    }

    private static <T> void serve(net.neoforged.neoforge.network.handling.IPayloadContext x, T m, BiConsumer<ServerPlayer, T> h) {
        x.enqueueWork(() -> { if (x.player() instanceof ServerPlayer p) h.accept(p, m); });
    }
}
