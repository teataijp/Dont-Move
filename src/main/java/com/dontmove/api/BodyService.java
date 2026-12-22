package com.dontmove.api;

import com.dontmove.core.RagdollCause;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

import java.util.UUID;

/** Implemented by the body module: one server-owned living body per player. Works in the lobby (no damage) and in rounds. */
public interface BodyService {
    /**
     * Starts or re-launches a ragdoll. velocity is blocks/tick. lockTicks blocks recovery (taser: 60).
     * source is credited for impact damage. Refuses creatures; callers revert or stagger them instead.
     */
    default boolean ragdoll(ServerPlayer p, RagdollCause cause, Vec3 velocity, int lockTicks, @Nullable UUID source) { return false; }
    default boolean isRagdolled(UUID id) { return false; }
    /** Last validated pelvis position, or null. */
    default @Nullable Vec3 pelvis(UUID id) { return null; }
    default void impulse(UUID id, Vec3 velocity) {}
    /** Removes the body without recovery (death, reset). The player stays at the last validated position. */
    default void clear(UUID id) {}
    default void clearAll() {}
}
