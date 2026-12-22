package com.dontmove.api;

import com.dontmove.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import javax.annotation.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Implemented by the round module. */
public interface RoundService {
    default RoundPhase phase() { return RoundPhase.LOBBY; }
    /** Monotonically increasing. Clients echo it; stale ids are rejected. */
    default int roundId() { return 0; }
    /** The frozen snapshot during a round, otherwise the host's current lobby settings. */
    default RoundSettings settings() { return RoundSettings.DEFAULT; }
    /** Ticks since control returned to players; tick zero is the first active tick. */
    default int activeTicks() { return 0; }
    default int remainingTicks() { return 0; }
    default @Nullable Participant participant(UUID id) { return null; }
    default Collection<Participant> participants() { return List.of(); }
    /** ACTIVE phase, in the roster and alive. The gate for every gameplay action. */
    default boolean isLiving(ServerPlayer p) { return false; }
    default boolean isGhost(UUID id) { return false; }
    /** True for unranked solo/dev rounds. */
    default boolean isTrial() { return false; }
    /** The result is in and screens are still fading to black: nothing may visibly change yet. */
    default boolean fading() { return false; }
    default @Nullable UUID host() { return null; }
    /** Called by HealthService exactly when a pool hits zero, and by the round module itself for disconnects. Idempotent. */
    default void onDeath(ServerPlayer p, Hit hit) {}
    /** Called by TaskService after a job commits permanently. Triggers the victory check. */
    default void onObjectiveCommitted(ResourceLocation task, Collection<UUID> contributors) {}
    default void stat(@Nullable UUID id, Stat s, double amount) {}
    /** Starts a round from the lobby. Returns an error message or null. Used by the host panel and by dev fixtures. */
    default @Nullable String start(MinecraftServer server, @Nullable UUID requester) { return "Round module missing"; }
}
