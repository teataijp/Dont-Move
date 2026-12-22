package com.dontmove.round;

import com.dontmove.DontMove;
import com.dontmove.api.VoiceService;
import com.dontmove.core.*;
import com.dontmove.round.client.RoundClientNet;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Function;

/** Payloads of the round module. Only Role and Fellows are secret; everything else is identical public or own state. */
public final class RoundNet {
    private RoundNet() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) { return new CustomPacketPayload.Type<>(DontMove.id("round/" + name)); }
    private static <T> StreamCodec<RegistryFriendlyByteBuf, T> codec(BiConsumer<FriendlyByteBuf, T> w, Function<FriendlyByteBuf, T> r) {
        return StreamCodec.of((b, v) -> w.accept(b, v), r::apply);
    }

    /** Clock baseline and the receiver's own life state. Never says anything about roles or other players. */
    public record State(RoundPhase phase, int roundId, int activeTicks, int remaining, int lockTicks, int phaseLeft,
                        boolean alive, boolean ghost, boolean trial, boolean host, boolean participant) implements CustomPacketPayload {
        static final Type<State> TYPE = RoundNet.type("state");
        static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = codec((b, s) -> {
            b.writeEnum(s.phase); b.writeVarInt(s.roundId); b.writeVarInt(s.activeTicks); b.writeVarInt(s.remaining); b.writeVarInt(s.lockTicks); b.writeVarInt(s.phaseLeft);
            b.writeByte((s.alive ? 1 : 0) | (s.ghost ? 2 : 0) | (s.trial ? 4 : 0) | (s.host ? 8 : 0) | (s.participant ? 16 : 0));
        }, b -> {
            RoundPhase p = b.readEnum(RoundPhase.class); int id = b.readVarInt(), a = b.readVarInt(), r = b.readVarInt(), l = b.readVarInt(), f = b.readVarInt(), m = b.readByte();
            return new State(p, id, a, r, l, f, (m & 1) != 0, (m & 2) != 0, (m & 4) != 0, (m & 8) != 0, (m & 16) != 0);
        });
        @Override public Type<State> type() { return TYPE; }
    }

    /** Unicast: the receiver's own role. */
    public record OwnRole(int roundId, Role role) implements CustomPacketPayload {
        static final Type<OwnRole> TYPE = RoundNet.type("role");
        static final StreamCodec<RegistryFriendlyByteBuf, OwnRole> CODEC = codec((b, r) -> { b.writeVarInt(r.roundId); b.writeEnum(r.role); }, b -> new OwnRole(b.readVarInt(), b.readEnum(Role.class)));
        @Override public Type<OwnRole> type() { return TYPE; }
    }

    /** Unicast to living aliens: the other living aliens. */
    public record Fellows(int roundId, List<UUID> aliens) implements CustomPacketPayload {
        static final Type<Fellows> TYPE = RoundNet.type("fellows");
        static final StreamCodec<RegistryFriendlyByteBuf, Fellows> CODEC = codec((b, f) -> { b.writeVarInt(f.roundId); b.writeCollection(f.aliens, UUIDUtil.STREAM_CODEC); },
                b -> new Fellows(b.readVarInt(), b.readList(UUIDUtil.STREAM_CODEC)));
        @Override public Type<Fellows> type() { return TYPE; }
    }

    /** Unicast to ghosts: everyone who is a ghost, so they can be drawn. */
    public record Ghosts(List<UUID> ghosts) implements CustomPacketPayload {
        static final Type<Ghosts> TYPE = RoundNet.type("ghosts");
        static final StreamCodec<RegistryFriendlyByteBuf, Ghosts> CODEC = codec((b, g) -> b.writeCollection(g.ghosts, UUIDUtil.STREAM_CODEC), b -> new Ghosts(b.readList(UUIDUtil.STREAM_CODEC)));
        @Override public Type<Ghosts> type() { return TYPE; }
    }

    public record Line(GameProfile profile, Role role, boolean alive, float[] stats) {
        public double stat(Stat s) { return s.ordinal() < stats.length ? stats[s.ordinal()] : 0; }
    }
    /** award is an Awards.Kind ordinal, player an index into lines. */
    public record Given(int award, int player, float value) {}
    /** Sent only once the round is over, when roles are public. */
    public record Results(int roundId, Victory.Cause cause, boolean trial, int ticks, List<Line> lines, List<Given> awards) implements CustomPacketPayload {
        static final Type<Results> TYPE = RoundNet.type("results");
        static final StreamCodec<RegistryFriendlyByteBuf, Results> CODEC = codec((b, r) -> {
            b.writeVarInt(r.roundId); b.writeEnum(r.cause); b.writeBoolean(r.trial); b.writeVarInt(r.ticks);
            b.writeCollection(r.lines, (c, l) -> { ByteBufCodecs.GAME_PROFILE.encode(c, l.profile); c.writeEnum(l.role); c.writeBoolean(l.alive); writeStats(c, l.stats); });
            b.writeCollection(r.awards, (c, g) -> { c.writeVarInt(g.award); c.writeVarInt(g.player); c.writeFloat(g.value); });
        }, b -> new Results(b.readVarInt(), b.readEnum(Victory.Cause.class), b.readBoolean(), b.readVarInt(),
                b.readList(c -> new Line(ByteBufCodecs.GAME_PROFILE.decode(c), c.readEnum(Role.class), c.readBoolean(), readStats(c))),
                b.readList(c -> new Given(c.readVarInt(), c.readVarInt(), c.readFloat()))));
        @Override public Type<Results> type() { return TYPE; }
    }

    public record Seat(UUID id, String name, VoiceService.Status voice) {}
    public record Warning(String key, String arg) {}
    /** Everything the settings panel shows. Contains no role data because none exists in the lobby. */
    public record Panel(boolean open, @Nullable UUID host, List<Seat> roster, List<Warning> warnings, RoundSettings settings, List<String> presets, String notice) implements CustomPacketPayload {
        static final Type<Panel> TYPE = RoundNet.type("panel");
        static final StreamCodec<RegistryFriendlyByteBuf, Panel> CODEC = codec((b, p) -> {
            b.writeBoolean(p.open); b.writeNullable(p.host, UUIDUtil.STREAM_CODEC);
            b.writeCollection(p.roster, (c, s) -> { c.writeUUID(s.id); c.writeUtf(s.name); c.writeEnum(s.voice); });
            b.writeCollection(p.warnings, (c, w) -> { c.writeUtf(w.key); c.writeUtf(w.arg); });
            for (Setting s : Setting.values()) b.writeDouble(p.settings.get(s));
            b.writeCollection(p.presets, FriendlyByteBuf::writeUtf); b.writeUtf(p.notice);
        }, b -> {
            boolean open = b.readBoolean(); UUID host = b.readNullable(UUIDUtil.STREAM_CODEC);
            List<Seat> roster = b.readList(c -> new Seat(c.readUUID(), c.readUtf(), c.readEnum(VoiceService.Status.class)));
            List<Warning> warnings = b.readList(c -> new Warning(c.readUtf(), c.readUtf()));
            Map<Setting, Double> m = new EnumMap<>(Setting.class);
            for (Setting s : Setting.values()) m.put(s, b.readDouble());
            return new Panel(open, host, roster, warnings, new RoundSettings(m), b.readList(FriendlyByteBuf::readUtf), b.readUtf());
        });
        @Override public Type<Panel> type() { return TYPE; }
    }

    public record Rank(UUID id, String name, float[] stats, Map<String, Integer> awards) {
        public double stat(Stat s) { return s.ordinal() < stats.length ? stats[s.ordinal()] : 0; }
    }
    /** last is a one-line summary of the previous recorded round, or empty. */
    public record Leaderboard(List<Rank> ranks, String last) implements CustomPacketPayload {
        static final Type<Leaderboard> TYPE = RoundNet.type("leaderboard");
        static final StreamCodec<RegistryFriendlyByteBuf, Leaderboard> CODEC = codec((b, l) -> {
            b.writeCollection(l.ranks, (c, r) -> { c.writeUUID(r.id); c.writeUtf(r.name); writeStats(c, r.stats); c.writeMap(r.awards, FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeVarInt); });
            b.writeUtf(l.last);
        }, b -> new Leaderboard(b.readList(c -> new Rank(c.readUUID(), c.readUtf(), readStats(c), c.readMap(FriendlyByteBuf::readUtf, FriendlyByteBuf::readVarInt))), b.readUtf()));
        @Override public Type<Leaderboard> type() { return TYPE; }
    }

    /** The only client request type. READY says the Atrium is drawn; it is the same for both roles and only shortens a wait. Ops marked host are accepted from the current host in the lobby only. */
    public enum Op {
        OPEN(false), CLOSE(false), OBSERVE(false), SHUTTLE(false), EXIT_TRIAL(false), READY(false),
        SET(true), RESET(true), PRESET_SAVE(true), PRESET_LOAD(true), PRESET_DELETE(true), TRANSFER(true), START(true);
        public final boolean host;
        Op(boolean host) { this.host = host; }
    }
    public record Action(int roundId, Op op, String arg, double value) implements CustomPacketPayload {
        static final Type<Action> TYPE = RoundNet.type("action");
        static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = codec((b, a) -> { b.writeVarInt(a.roundId); b.writeEnum(a.op); b.writeUtf(a.arg, 64); b.writeDouble(a.value); },
                b -> new Action(b.readVarInt(), b.readEnum(Op.class), b.readUtf(64), b.readDouble()));
        @Override public Type<Action> type() { return TYPE; }
    }

    static float[] pack(Map<Stat, Double> m) {
        float[] f = new float[Stat.values().length];
        m.forEach((s, v) -> f[s.ordinal()] = v.floatValue());
        return f;
    }
    private static void writeStats(FriendlyByteBuf b, float[] f) { b.writeVarInt(f.length); for (float v : f) b.writeFloat(v); }
    private static float[] readStats(FriendlyByteBuf b) {
        int n = b.readVarInt();
        if (n < 0 || n > 256) throw new io.netty.handler.codec.DecoderException("bad statistics length");
        float[] f = new float[n];
        for (int i = 0; i < n; i++) f[i] = b.readFloat();
        return f;
    }

    static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToClient(State.TYPE, State.CODEC, (p, c) -> RoundClientNet.state(p));
        r.playToClient(OwnRole.TYPE, OwnRole.CODEC, (p, c) -> RoundClientNet.role(p));
        r.playToClient(Fellows.TYPE, Fellows.CODEC, (p, c) -> RoundClientNet.fellows(p));
        r.playToClient(Ghosts.TYPE, Ghosts.CODEC, (p, c) -> RoundClientNet.ghosts(p));
        r.playToClient(Results.TYPE, Results.CODEC, (p, c) -> RoundClientNet.results(p));
        r.playToClient(Panel.TYPE, Panel.CODEC, (p, c) -> RoundClientNet.panel(p));
        r.playToClient(Leaderboard.TYPE, Leaderboard.CODEC, (p, c) -> RoundClientNet.leaderboard(p));
        r.playToServer(Action.TYPE, Action.CODEC, (p, c) -> { if (c.player() instanceof ServerPlayer sp) RoundModule.ENGINE.action(sp, p); });
    }
}
