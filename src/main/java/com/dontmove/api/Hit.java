package com.dontmove.api;

import com.dontmove.core.DamageKind;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

import java.util.UUID;

/** One resolved damage event. hp is final: head and distance multipliers are applied by the caller. impulse is blocks/tick. */
public record Hit(float hp, DamageKind kind, @Nullable UUID attacker, Vec3 impulse, boolean head) {
    public static Hit of(float hp, DamageKind kind, @Nullable UUID attacker) { return new Hit(hp, kind, attacker, Vec3.ZERO, false); }
}
