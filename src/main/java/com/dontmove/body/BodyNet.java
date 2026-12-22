package com.dontmove.body;

import com.dontmove.DontMove;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Wire format. No client ever sends a pose or a position: the two requests carry only the body serial or an intended velocity. */
public final class BodyNet {
    private BodyNet() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) { return new CustomPacketPayload.Type<>(DontMove.id("body/" + name)); }
    private static void vec(FriendlyByteBuf b, Vec3 v) { b.writeFloat((float) v.x); b.writeFloat((float) v.y); b.writeFloat((float) v.z); }
    private static Vec3 vec(FriendlyByteBuf b) { return new Vec3(b.readFloat(), b.readFloat(), b.readFloat()); }
    private static void point(FriendlyByteBuf b, Vec3 v) { b.writeDouble(v.x); b.writeDouble(v.y); b.writeDouble(v.z); }
    private static Vec3 point(FriendlyByteBuf b) { return new Vec3(b.readDouble(), b.readDouble(), b.readDouble()); }

    /** A body exists or was launched again. lock is how long it cannot get up. */
    public record Start(int serial, int entity, UUID player, byte cause, Vec3 pos, Vec3 vel, float yaw, int lock) implements CustomPacketPayload {
        public static final Type<Start> TYPE = BodyNet.type("start");
        public static final StreamCodec<FriendlyByteBuf, Start> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.serial); b.writeVarInt(p.entity); b.writeUUID(p.player); b.writeByte(p.cause); point(b, p.pos); vec(b, p.vel); b.writeFloat(p.yaw); b.writeVarInt(p.lock);
        }, b -> new Start(b.readVarInt(), b.readVarInt(), b.readUUID(), b.readByte(), point(b), vec(b), b.readFloat(), b.readVarInt()));
        @Override public Type<Start> type() { return TYPE; }
    }

    public static final int GROUNDED = 1, ASLEEP = 2;

    /** Accepted pelvis path, one per tick while moving. */
    public record Frame(int serial, UUID player, int sequence, Vec3 pos, Vec3 vel, float yaw, byte flags) implements CustomPacketPayload {
        public static final Type<Frame> TYPE = BodyNet.type("frame");
        public static final StreamCodec<FriendlyByteBuf, Frame> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.serial); b.writeUUID(p.player); b.writeVarInt(p.sequence); point(b, p.pos); vec(b, p.vel); b.writeFloat(p.yaw); b.writeByte(p.flags);
        }, b -> new Frame(b.readVarInt(), b.readUUID(), b.readVarInt(), point(b), vec(b), b.readFloat(), b.readByte()));
        @Override public Type<Frame> type() { return TYPE; }
    }

    /** Final transform. recovered false means the body was simply removed (death, reset, disconnect). */
    public record End(int serial, UUID player, boolean recovered, Vec3 feet, float yaw, byte pose) implements CustomPacketPayload {
        public static final Type<End> TYPE = BodyNet.type("end");
        public static final StreamCodec<FriendlyByteBuf, End> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.serial); b.writeUUID(p.player); b.writeBoolean(p.recovered); point(b, p.feet); b.writeFloat(p.yaw); b.writeByte(p.pose);
        }, b -> new End(b.readVarInt(), b.readUUID(), b.readBoolean(), point(b), b.readFloat(), b.readByte()));
        @Override public Type<End> type() { return TYPE; }
    }

    public static final int ACK_STUNNED = 0, ACK_MOVING = 1, ACK_BLOCKED = 2;

    /** Private reply to the owner: the request is queued, and why. */
    public record Ack(int serial, byte reason) implements CustomPacketPayload {
        public static final Type<Ack> TYPE = BodyNet.type("ack");
        public static final StreamCodec<FriendlyByteBuf, Ack> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.serial); b.writeByte(p.reason); }, b -> new Ack(b.readVarInt(), b.readByte()));
        @Override public Type<Ack> type() { return TYPE; }
    }

    /** Z. The velocity is a hint, bounded on the server by what the player was really doing. */
    public record Collapse(int round, Vec3 vel) implements CustomPacketPayload {
        public static final Type<Collapse> TYPE = BodyNet.type("collapse");
        public static final StreamCodec<FriendlyByteBuf, Collapse> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.round); vec(b, p.vel); }, b -> new Collapse(b.readVarInt(), vec(b)));
        @Override public Type<Collapse> type() { return TYPE; }
    }

    /** Space. */
    public record Recover(int round, int serial) implements CustomPacketPayload {
        public static final Type<Recover> TYPE = BodyNet.type("recover");
        public static final StreamCodec<FriendlyByteBuf, Recover> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.round); b.writeVarInt(p.serial); }, b -> new Recover(b.readVarInt(), b.readVarInt()));
        @Override public Type<Recover> type() { return TYPE; }
    }
}
