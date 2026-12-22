package com.dontmove.body;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Who is limp, per side. Read by mixins on hot paths, so it is just a set lookup. */
public final class BodyGate {
    public static final Set<UUID> SERVER = ConcurrentHashMap.newKeySet(), CLIENT = ConcurrentHashMap.newKeySet();
    private BodyGate() {}

    public static boolean limp(Entity e) {
        return e instanceof Player && !(e.level().isClientSide ? CLIENT : SERVER).isEmpty() && (e.level().isClientSide ? CLIENT : SERVER).contains(e.getUUID());
    }

    /** Implemented by the server connection. */
    public interface Link {
        /** Forget any suspicion of flying and any outstanding teleport: the body is the authority now. */
        void dontmove$yieldToBody();
    }
}
