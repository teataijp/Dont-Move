package com.dontmove.task;

import com.dontmove.DontMove;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/** Wire format. Public state travels as entity data; only these carry anything addressed to one person. */
public final class TaskNet {
    private TaskNet() {}

    /** Public list for Tab and the wall monitors. */
    public record Views(List<View> list) implements CustomPacketPayload {
        public static final Type<Views> TYPE = new Type<>(DontMove.id("task/views"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Views> CODEC = codec((v, b) -> {
            b.writeVarInt(v.list.size());
            for (View w : v.list) { b.writeByte(w.job); b.writeBoolean(w.extra); b.writeByte(w.room); b.writeBoolean(w.done); b.writeByte(w.quarters); b.writeDouble(w.x); b.writeDouble(w.y); b.writeDouble(w.z); }
        }, b -> {
            int n = Math.min(32, b.readVarInt());
            List<View> l = new ArrayList<>(n);
            for (int i = 0; i < n; i++) l.add(new View(b.readByte(), b.readBoolean(), b.readByte(), b.readBoolean(), b.readByte(), b.readDouble(), b.readDouble(), b.readDouble()));
            return new Views(l);
        });
        @Override public Type<Views> type() { return TYPE; }
    }
    /** Progress is deliberately coarse. extra marks a further station of a job already listed. */
    public record View(int job, boolean extra, int room, boolean done, int quarters, double x, double y, double z) {}

    /** Private display of one workstation, only for whoever may read it right now. An empty tag takes it away. */
    public record Clue(int entity, CompoundTag tag) implements CustomPacketPayload {
        public static final Type<Clue> TYPE = new Type<>(DontMove.id("task/clue"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Clue> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Clue::entity, ByteBufCodecs.COMPOUND_TAG, Clue::tag, Clue::new);
        @Override public Type<Clue> type() { return TYPE; }
    }
    /** Pad operator feedback. result: 0 none, 1 correct, 2 wrong. Never says which arrow was wanted. */
    public record PadState(boolean on, boolean reader, int result) implements CustomPacketPayload {
        public static final Type<PadState> TYPE = new Type<>(DontMove.id("task/pad"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PadState> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, PadState::on, ByteBufCodecs.BOOL, PadState::reader, ByteBufCodecs.VAR_INT, PadState::result, PadState::new);
        @Override public Type<PadState> type() { return TYPE; }
    }
    /** Short private line under the crosshair. */
    public record Note(String key, boolean good) implements CustomPacketPayload {
        public static final Type<Note> TYPE = new Type<>(DontMove.id("task/note"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Note> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Note::key, ByteBufCodecs.BOOL, Note::good, Note::new);
        @Override public Type<Note> type() { return TYPE; }
    }
    /** Somebody is visibly working; drives third-person poses. */
    public record Work(int entity, int style) implements CustomPacketPayload {
        public static final Type<Work> TYPE = new Type<>(DontMove.id("task/work"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Work> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Work::entity, ByteBufCodecs.VAR_INT, Work::style, Work::new);
        @Override public Type<Work> type() { return TYPE; }
    }
    /** Client: use one control, first press or held repeat. */
    public record Use(int round, int entity, int part) implements CustomPacketPayload {
        public static final Type<Use> TYPE = new Type<>(DontMove.id("task/use"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Use> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Use::round, ByteBufCodecs.VAR_INT, Use::entity, ByteBufCodecs.VAR_INT, Use::part, Use::new);
        @Override public Type<Use> type() { return TYPE; }
    }
    /** Client on the pad: 0 up, 1 left, 2 down, 3 right, 4 step off. */
    public record PadKey(int round, int key) implements CustomPacketPayload {
        public static final Type<PadKey> TYPE = new Type<>(DontMove.id("task/pad_key"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PadKey> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, PadKey::round, ByteBufCodecs.VAR_INT, PadKey::key, PadKey::new);
        @Override public Type<PadKey> type() { return TYPE; }
    }

    private static <T> StreamCodec<RegistryFriendlyByteBuf, T> codec(BiConsumer<T, RegistryFriendlyByteBuf> w, Function<RegistryFriendlyByteBuf, T> r) {
        return StreamCodec.of((b, v) -> w.accept(v, b), r::apply);
    }

    static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToClient(Views.TYPE, Views.CODEC, (p, c) -> client(p));
        r.playToClient(Clue.TYPE, Clue.CODEC, (p, c) -> client(p));
        r.playToClient(PadState.TYPE, PadState.CODEC, (p, c) -> client(p));
        r.playToClient(Note.TYPE, Note.CODEC, (p, c) -> client(p));
        r.playToClient(Work.TYPE, Work.CODEC, (p, c) -> client(p));
        r.playToServer(Use.TYPE, Use.CODEC, (p, c) -> { if (c.player() instanceof ServerPlayer s && TaskModule.MANAGER != null) TaskModule.MANAGER.onUse(s, p); });
        r.playToServer(PadKey.TYPE, PadKey.CODEC, (p, c) -> { if (c.player() instanceof ServerPlayer s && TaskModule.MANAGER != null) TaskModule.MANAGER.onPad(s, p); });
    }

    private static void client(CustomPacketPayload p) {
        if (FMLEnvironment.dist == Dist.CLIENT) com.dontmove.task.client.TaskClientState.receive(p);
    }
}
