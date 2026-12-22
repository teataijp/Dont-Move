package com.dontmove.api;

import java.util.UUID;

/** Implemented by the audio module. */
public interface VoiceService {
    enum Status { CONNECTED, DISCONNECTED, UNKNOWN }
    default Status status(UUID player) { return Status.UNKNOWN; }
    /** Call after any phase, life or presence change. Bumps the voice epoch so queued packets are dropped. */
    default void refreshAudiences() {}
}
