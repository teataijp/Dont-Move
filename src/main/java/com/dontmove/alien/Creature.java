package com.dontmove.alien;

import com.dontmove.core.Form;
import com.dontmove.core.Struggle;
import net.minecraft.server.level.ServerPlayer;
import javax.annotation.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Server state of one alien's body for the current round. */
final class Creature {
    static final int LUNGE = 0, GRAB = 1, STAB = 2, SWEEP = 3, LISTEN = 4, CLAW = 5;

    /** One carried player. */
    static final class Hold {
        final Creature by;
        final ServerPlayer victim;
        final Struggle struggle = new Struggle();
        Hold(Creature by, ServerPlayer victim) { this.by = by; this.victim = victim; }
    }

    final UUID id;
    ServerPlayer p;
    Form form = Form.HUMAN;
    int formTicks;
    /** Active-clock tick at which each ability is ready again. */
    final int[] ready = new int[6];

    @Nullable Attack attack;
    int attackTick;
    final Set<UUID> struck = new HashSet<>();
    boolean leftClaw;
    int listen, stagger, recover;

    @Nullable Hold hold;
    @Nullable SurfaceMover surface;
    double stepBudget, driftBudget;
    int correction;

    boolean inVent;
    @Nullable net.minecraft.world.entity.Pose forcedPose;
    float exitYaw;
    @Nullable VentPath path;
    int pathTick, tail, tailVent = -1, dropGrab;

    int timersIn;
    double speedMod = Double.NaN;

    Creature(UUID id) { this.id = id; }

    boolean transition() { return form == Form.MORPHING || form == Form.REVERTING; }
    /** Free to start something new as the creature. */
    boolean idle() { return form == Form.CREATURE && attack == null && listen == 0 && stagger == 0 && recover == 0 && path == null && tail == 0; }
    /** The server owns this player's position; their movement packets only turn the head. */
    boolean locked() { return surface != null || path != null || tail > 0; }
    AlienBody.Mode mode() {
        if (!form.creaturePool()) return AlienBody.Mode.NONE;
        return surface != null ? AlienBody.Mode.SURFACE : (path == null ? inVent : path.low(pathTick)) ? AlienBody.Mode.VENT : AlienBody.Mode.STAND;
    }
}
