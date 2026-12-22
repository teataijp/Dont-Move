package com.dontmove.api;

import net.minecraft.server.level.ServerPlayer;

/** Implemented by the player module. The only path through which players lose health on the station. */
public interface HealthService {
    /** Applies a hit to the active pool. No effect outside ACTIVE, on ghosts, or in the lobby. Returns true if it landed. */
    default boolean hurt(ServerPlayer victim, Hit hit) { return false; }
    /** Restores stamina (0..1) and suppresses exhaustion for the given ticks (food). */
    default void feed(ServerPlayer p, float stamina, int suppressTicks) {}
}
