package com.dontmove.api;

import net.minecraft.server.level.ServerLevel;

/** Implemented by the lobby module. */
public interface LobbyService {
    /** Removes practice gear before a round. */
    default void close(ServerLevel level) {}
    /** Restocks activities when everyone is back. */
    default void open(ServerLevel level) {}
}
