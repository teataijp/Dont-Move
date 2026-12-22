package com.dontmove.lobby;

import com.dontmove.DontMove;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Shuttle traffic: machine state out, machine input and gear use in. */
public final class LobbyNet {
    private LobbyNet() {}

    public record State(BlockPos pos, byte[] data) implements CustomPacketPayload {
        static final Type<State> TYPE = new Type<>(DontMove.id("lobby/state"));
        static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, State::pos, ByteBufCodecs.byteArray(16384), State::data, State::new);
        @Override public Type<State> type() { return TYPE; }
    }
    public record Act(BlockPos pos, int code, int arg) implements CustomPacketPayload {
        static final Type<Act> TYPE = new Type<>(DontMove.id("lobby/act"));
        static final StreamCodec<RegistryFriendlyByteBuf, Act> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Act::pos, ByteBufCodecs.VAR_INT, Act::code, ByteBufCodecs.VAR_INT, Act::arg, Act::new);
        @Override public Type<Act> type() { return TYPE; }
    }
    /** Primary use (throw, fire, eat) or put down of the held shuttle item. ticks is how long the key was held. */
    public record Gear(boolean drop, int ticks) implements CustomPacketPayload {
        static final Type<Gear> TYPE = new Type<>(DontMove.id("lobby/gear"));
        static final StreamCodec<RegistryFriendlyByteBuf, Gear> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Gear::drop, ByteBufCodecs.VAR_INT, Gear::ticks, Gear::new);
        @Override public Type<Gear> type() { return TYPE; }
    }

    static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToClient(State.TYPE, State.CODEC, (m, c) -> { if (FMLEnvironment.dist.isClient()) c.enqueueWork(() -> com.dontmove.lobby.client.LobbyClient.state(m)); });
        r.playToServer(Act.TYPE, Act.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) c.enqueueWork(() -> Lobby.act(p, m)); });
        r.playToServer(Gear.TYPE, Gear.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) c.enqueueWork(() -> Lobby.gear(p, m)); });
    }
}
