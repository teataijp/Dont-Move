package com.dontmove.lobby;

import com.dontmove.api.Net;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Hosts one Machine and mirrors its public state to clients as a small byte block. */
public final class MachineEntity extends BlockEntity {
    private final Machine machine;

    public MachineEntity(BlockPos p, BlockState s) {
        super(LobbyContent.MACHINE.get(), p, s);
        machine = ((MachineBlock) s.getBlock()).kind.create(this);
    }

    public Machine machine() { return machine; }

    void serverTick() {
        ServerLevel l = (ServerLevel) level;
        if (l == null) return;
        machine.checkUser(l);
        machine.tick(l);
        if (!machine.dirty) return;
        machine.dirty = false;
        LobbyNet.State packet = null;
        for (ServerPlayer p : l.getChunkSource().chunkMap.getPlayers(new net.minecraft.world.level.ChunkPos(worldPosition), false)) {
            if (packet == null) packet = new LobbyNet.State(worldPosition, bytes());
            Net.to(p, packet);
        }
    }

    byte[] bytes() {
        FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.buffer());
        b.writeBoolean(machine.user != null);
        if (machine.user != null) b.writeUUID(machine.user);
        machine.write(b);
        byte[] out = new byte[b.readableBytes()];
        b.readBytes(out); b.release();
        return out;
    }

    /** Client only. */
    public void accept(byte[] data) {
        FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
        machine.user = b.readBoolean() ? b.readUUID() : null;
        machine.read(b);
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = new CompoundTag(); t.putByteArray("state", bytes()); return t; }
    @Override public void handleUpdateTag(CompoundTag t, HolderLookup.Provider r) { if (t.contains("state")) accept(t.getByteArray("state")); }
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); machine.save(t); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); machine.load(t); }
}
