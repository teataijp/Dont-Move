package com.dontmove.player;

import com.dontmove.DontMove;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** Every packet of the player module. */
public final class Payloads {
    private Payloads() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> named(String name) { return new CustomPacketPayload.Type<>(DontMove.id("player/" + name)); }
    private static <T> StreamCodec<RegistryFriendlyByteBuf, T> codec(java.util.function.BiConsumer<T, FriendlyByteBuf> w, java.util.function.Function<FriendlyByteBuf, T> r) {
        return StreamCodec.of((b, v) -> w.accept(v, b), r::apply);
    }

    /** Client asks to use an Interactive. entityId is -1 for a block. at is the crosshair hit point. */
    public record Interact(int roundId, int entityId, BlockPos pos, Direction face, Vec3 at) implements CustomPacketPayload {
        public static final Type<Interact> TYPE = named("interact");
        public static final StreamCodec<RegistryFriendlyByteBuf, Interact> CODEC = codec((v, b) -> {
            b.writeVarInt(v.roundId); b.writeVarInt(v.entityId); b.writeBlockPos(v.pos); b.writeEnum(v.face); b.writeVec3(v.at);
        }, b -> new Interact(b.readVarInt(), b.readVarInt(), b.readBlockPos(), b.readEnum(Direction.class), b.readVec3()));
        @Override public Type<Interact> type() { return TYPE; }
    }

    /** What the player's body is asked to do right now: a mask of the Act bits plus MOVING. */
    public record Intent(byte flags) implements CustomPacketPayload {
        public static final Type<Intent> TYPE = named("intent");
        public static final StreamCodec<RegistryFriendlyByteBuf, Intent> CODEC = codec((v, b) -> b.writeByte(v.flags), b -> new Intent(b.readByte()));
        @Override public Type<Intent> type() { return TYPE; }
    }

    /** Public body language of one player, for everyone who can see them. */
    public record Act(int entityId, byte flags) implements CustomPacketPayload {
        public static final int POINT = 1, INSPECT = 2, MOVING = 4, TIRED = 8, REACH = 16, SURRENDER = 32;
        public static final Type<Act> TYPE = named("act");
        public static final StreamCodec<RegistryFriendlyByteBuf, Act> CODEC = codec((v, b) -> { b.writeVarInt(v.entityId); b.writeByte(v.flags); }, b -> new Act(b.readVarInt(), b.readByte()));
        @Override public Type<Act> type() { return TYPE; }
    }

    /** Private vitals. other is the inactive pool (aliens only) or -1. */
    public record Vitals(float health, float max, float other, float otherMax, boolean creature, float stamina, int suppressed) implements CustomPacketPayload {
        public static final Type<Vitals> TYPE = named("vitals");
        public static final StreamCodec<RegistryFriendlyByteBuf, Vitals> CODEC = codec((v, b) -> {
            b.writeFloat(v.health); b.writeFloat(v.max); b.writeFloat(v.other); b.writeFloat(v.otherMax); b.writeBoolean(v.creature); b.writeFloat(v.stamina); b.writeVarInt(v.suppressed);
        }, b -> new Vitals(b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readBoolean(), b.readFloat(), b.readVarInt()));
        @Override public Type<Vitals> type() { return TYPE; }
    }

    /** Adds velocity (blocks per tick) to the receiving player, on top of their own momentum. */
    public record Shove(Vec3 velocity) implements CustomPacketPayload {
        public static final Type<Shove> TYPE = named("shove");
        public static final StreamCodec<RegistryFriendlyByteBuf, Shove> CODEC = codec((v, b) -> b.writeVec3(v.velocity), b -> new Shove(b.readVec3()));
        @Override public Type<Shove> type() { return TYPE; }
    }
}
