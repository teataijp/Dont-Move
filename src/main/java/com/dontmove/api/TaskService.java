package com.dontmove.api;

import net.minecraft.server.level.ServerLevel;

import java.util.UUID;

/** Implemented by the task module. */
public interface TaskService {
    default void beginRound(ServerLevel level, long seed, int count) {}
    default void clear(ServerLevel level) {}
    /** Death, disconnect, transformation, ragdoll, capture: gives up stations and reservations. */
    default void releaseAll(UUID player) {}
    default int completed() { return 0; }
    default int total() { return 0; }
    default boolean allComplete() { return total() > 0 && completed() >= total(); }
}
