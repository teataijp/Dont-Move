package com.dontmove.item;

import com.dontmove.DontMove;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/** Payloads of the item module. The client installs sink; a dedicated server never loads client classes. */
public final class ItemNet {
    private ItemNet() {}
    public static volatile Consumer<CustomPacketPayload> sink = p -> {};

    /** Client requests. */
    public enum Req { DOWN, UP, AIM_ON, AIM_OFF, CHARGE_ON, CHARGE_OFF, DROP, THROW, INSPECT }
    /** Public body language, broadcast to everyone nearby. */
    public enum Act { FIRE, EMPTY, SWING, HIT, USE, EAT, EAT_STOP, SPRAY_ON, SPRAY_OFF, AIM_ON, AIM_OFF, CHARGE_ON, CHARGE_OFF, THROW, DROP, INSPECT, PICKUP }
    public enum Fx { SHATTER, FOAM_JET, EXTINGUISH, SQUIRT, PAGES, ZAP, SPLASH, CRUMBS, RING, WIPE }

    public static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String n) { return new CustomPacketPayload.Type<>(DontMove.id("item/" + n)); }

    public record Action(int round, Req req, int slot, float yaw, float pitch) implements CustomPacketPayload {
        public static final Type<Action> TYPE = ItemNet.type("action");
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.round); b.writeEnum(p.req); b.writeByte(p.slot); b.writeFloat(p.yaw); b.writeFloat(p.pitch); },
                b -> new Action(b.readVarInt(), b.readEnum(Req.class), b.readByte(), b.readFloat(), b.readFloat()));
        @Override public Type<Action> type() { return TYPE; }
    }

    /** Moving props of one tick: per entry id, position and packed rotation. */
    public record Motion(int[] ids, float[] pos, int[] rot) implements CustomPacketPayload {
        public static final Type<Motion> TYPE = ItemNet.type("motion");
        public static final StreamCodec<RegistryFriendlyByteBuf, Motion> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.ids.length);
            for (int i = 0; i < p.ids.length; i++) { b.writeVarInt(p.ids[i]); for (int k = 0; k < 3; k++) b.writeFloat(p.pos[i * 3 + k]); b.writeInt(p.rot[i]); }
        }, b -> {
            int n = Math.min(b.readVarInt(), 4096); int[] ids = new int[n], rot = new int[n]; float[] pos = new float[n * 3];
            for (int i = 0; i < n; i++) { ids[i] = b.readVarInt(); for (int k = 0; k < 3; k++) pos[i * 3 + k] = b.readFloat(); rot[i] = b.readInt(); }
            return new Motion(ids, pos, rot);
        });
        @Override public Type<Motion> type() { return TYPE; }

        /** Smallest-three quaternion in 32 bits. */
        public static int pack(double x, double y, double z, double w) {
            double[] v = {x, y, z, w}; int m = 0;
            for (int i = 1; i < 4; i++) if (Math.abs(v[i]) > Math.abs(v[m])) m = i;
            double s = v[m] < 0 ? -1 : 1; int out = m;
            for (int i = 0; i < 4; i++) if (i != m) out = out << 10 | (int) Math.round((Math.max(-.7072, Math.min(.7072, v[i] * s)) / .7072 * .5 + .5) * 1023);
            return out;
        }
        public static org.joml.Quaternionf unpack(int p) {
            int m = p >>> 30; float[] v = new float[4]; float sum = 0; int sh = 20;
            for (int i = 0; i < 4; i++) if (i != m) { v[i] = ((p >> sh & 1023) / 1023f - .5f) * 2 * .7072f; sum += v[i] * v[i]; sh -= 10; }
            v[m] = (float) Math.sqrt(Math.max(0, 1 - sum));
            return new org.joml.Quaternionf(v[0], v[1], v[2], v[3]).normalize();
        }
    }

    public record Anim(int entity, Act act, int prop) implements CustomPacketPayload {
        public static final Type<Anim> TYPE = ItemNet.type("anim");
        public static final StreamCodec<RegistryFriendlyByteBuf, Anim> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.entity); b.writeEnum(p.act); b.writeVarInt(p.prop); }, b -> new Anim(b.readVarInt(), b.readEnum(Act.class), b.readVarInt()));
        @Override public Type<Anim> type() { return TYPE; }
    }

    /** kinds: 0-5 block face, 6 nothing, 7 body, 8 loose object. The same for every kind of victim. */
    public record Shot(int shooter, int gun, float[] ends, byte[] kinds) implements CustomPacketPayload {
        public static final Type<Shot> TYPE = ItemNet.type("shot");
        public static final StreamCodec<RegistryFriendlyByteBuf, Shot> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.shooter); b.writeByte(p.gun); b.writeByte(p.kinds.length); b.writeBytes(p.kinds); for (float f : p.ends) b.writeFloat(f);
        }, b -> {
            int s = b.readVarInt(), g = b.readByte(), n = Math.max(0, Math.min(32, b.readByte())); byte[] k = new byte[n]; b.readBytes(k); float[] e = new float[n * 3];
            for (int i = 0; i < e.length; i++) e[i] = b.readFloat();
            return new Shot(s, g, e, k);
        });
        @Override public Type<Shot> type() { return TYPE; }
    }

    public record Effect(Fx fx, int source, int prop, Vec3 pos, Vec3 dir) implements CustomPacketPayload {
        public static final Type<Effect> TYPE = ItemNet.type("effect");
        public static final StreamCodec<RegistryFriendlyByteBuf, Effect> CODEC = StreamCodec.of(
                (b, p) -> { b.writeEnum(p.fx); b.writeVarInt(p.source + 1); b.writeVarInt(p.prop); b.writeVec3(p.pos); b.writeVec3(p.dir); },
                b -> new Effect(b.readEnum(Fx.class), b.readVarInt() - 1, b.readVarInt(), b.readVec3(), b.readVec3()));
        @Override public Type<Effect> type() { return TYPE; }
    }

    /** Private: rounds left in the gun this player is holding, -1 for none. */
    public record Ammo(int rounds) implements CustomPacketPayload {
        public static final Type<Ammo> TYPE = ItemNet.type("ammo");
        public static final StreamCodec<RegistryFriendlyByteBuf, Ammo> CODEC = StreamCodec.of((b, p) -> b.writeByte(p.rounds), b -> new Ammo(b.readByte()));
        @Override public Type<Ammo> type() { return TYPE; }
    }

    /** Private scanner reading. max 0 means nobody was in the beam. Carries health only. */
    public record Scan(float hp, float max, boolean self) implements CustomPacketPayload {
        public static final Type<Scan> TYPE = ItemNet.type("scan");
        public static final StreamCodec<RegistryFriendlyByteBuf, Scan> CODEC = StreamCodec.of(
                (b, p) -> { b.writeFloat(p.hp); b.writeFloat(p.max); b.writeBoolean(p.self); }, b -> new Scan(b.readFloat(), b.readFloat(), b.readBoolean()));
        @Override public Type<Scan> type() { return TYPE; }
    }

    static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToServer(Action.TYPE, Action.CODEC, (p, c) -> { if (c.player() instanceof ServerPlayer sp) Hands.receive(sp, p); });
        r.playToClient(Motion.TYPE, Motion.CODEC, (p, c) -> sink.accept(p));
        r.playToClient(Anim.TYPE, Anim.CODEC, (p, c) -> sink.accept(p));
        r.playToClient(Shot.TYPE, Shot.CODEC, (p, c) -> sink.accept(p));
        r.playToClient(Effect.TYPE, Effect.CODEC, (p, c) -> sink.accept(p));
        r.playToClient(Ammo.TYPE, Ammo.CODEC, (p, c) -> sink.accept(p));
        r.playToClient(Scan.TYPE, Scan.CODEC, (p, c) -> sink.accept(p));
    }
}
