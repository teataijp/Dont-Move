package com.dontmove.api;

import com.dontmove.core.*;
import javax.annotation.Nullable;

import java.util.EnumMap;
import java.util.UUID;

/**
 * Server-only record for one player in the current round. Role, form, life and locomotion are orthogonal.
 * Never send this object or its role to other clients. Items live in vanilla inventory slots 0 and 1 (single source of truth).
 */
public final class Participant {
    public final UUID uuid;
    public final String name;
    public final Role role;
    public final HealthPools health;
    public boolean alive = true;
    public boolean connected = true;
    public Form form = Form.HUMAN;
    public Locomotion locomotion = Locomotion.NORMAL;
    /** 0..1. Owned by the player module. */
    public float stamina = 1f;
    /** The alien holding this player, or the victim this alien holds. Owned by the alien module. */
    public @Nullable UUID capturedBy, victim;
    /** Serial of the active ragdoll body or -1. Owned by the body module. */
    public int bodySerial = -1;
    /** Active-clock deadlines, in RoundService.activeTicks() time. Owned by the alien module. */
    public int nextMorph, minStayUntil, attackLockUntil, damageLockUntil;
    public final EnumMap<Stat, Double> stats = new EnumMap<>(Stat.class);

    public Participant(UUID uuid, String name, Role role, HealthPools health) {
        this.uuid = uuid; this.name = name; this.role = role; this.health = health;
    }

    public boolean isAlien() { return role == Role.ALIEN; }
    public void add(Stat s, double v) { stats.merge(s, v, Double::sum); }
    public double stat(Stat s) { return stats.getOrDefault(s, 0.0); }
}
