package com.dontmove.api;

import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** Implemented by the alien module. */
public interface AlienService {
    default boolean isCreature(UUID id) { return false; }
    /** Any form other than plain human (includes both transitions). */
    default boolean isTransformed(UUID id) { return false; }
    default boolean isCaptured(UUID id) { return false; }
    default boolean isInVent(UUID id) { return false; }
    /** Taser: bypasses every revert restriction, starts the cooldown, releases any victim. */
    default void forceRevert(ServerPlayer alien) {}
    /** Heavy blow. The creature staggers and drops a victim when severity >= 1. */
    default void stagger(ServerPlayer alien, float severity) {}
    /** Clears capture pairing in either direction. Safe to call for anyone. */
    default void release(UUID either) {}
    default void clearAll() {}
}
