package com.dontmove.api;

import com.dontmove.core.NoiseKind;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

import java.util.UUID;

/** Implemented by the audio module: gameplay noise only, separate from the audible sound effect. */
public interface NoiseService {
    /** A living player made this noise with their body or voice. Reveals and tracks them until expiry. */
    default void player(Entity emitter, NoiseKind kind, float radiusScale) {}
    /** A disturbance at a place (prop impact, machine). Never reveals a player. */
    default void world(net.minecraft.server.level.ServerLevel level, Vec3 pos, NoiseKind kind, float radiusScale) {}
    /** Alien starts enhanced listening for exactly the given ticks. */
    default void setListening(UUID alien, int ticks) {}
    /** Removes queued pulses from this source at death. */
    default void flush(UUID source) {}
    default void clearAll() {}
}
