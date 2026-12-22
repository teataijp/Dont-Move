package com.dontmove.round;

import com.dontmove.round.mixin.ChunkMapAccessor;
import com.dontmove.round.mixin.TrackedEntityInvoker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Who is a ghost, on both logical sides, plus the network-level visibility refresh. Used by the mixins. */
public final class Ghosts {
    static final Set<UUID> SERVER = new HashSet<>();
    /** Points at ClientState.ghosts once the client has started. */
    public static Set<UUID> client = Set.of();
    private Ghosts() {}

    public static boolean is(Entity e) {
        if (!(e instanceof Player p)) return false;
        Set<UUID> s = p.level().isClientSide ? client : SERVER;
        return !s.isEmpty() && s.contains(p.getUUID());
    }

    /** Ghosts are only ever sent to other ghosts. */
    public static boolean hiddenFrom(Entity e, ServerPlayer viewer) { return is(e) && !is(viewer); }

    /** Re-evaluates who is sent which player right now instead of on the next chunk crossing. */
    static void refresh(ServerLevel level) {
        var map = ((ChunkMapAccessor) level.getChunkSource().chunkMap).dontmove$entityMap();
        for (ServerPlayer p : level.players())
            if (map.get(p.getId()) instanceof TrackedEntityInvoker t) t.dontmove$updatePlayers(level.players());
    }
}
